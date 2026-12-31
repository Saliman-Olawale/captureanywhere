/**
 * Links each capture to its person: the Contact or the Lead with the same email, otherwise a new Lead (ADR-016).
 * The only class that works without the rights of the user: the hub may not write a Lead.
 */
public without sharing class LeadCaptureMatcher {
    private static final String NO_COMPANY = '[Not provided]';

    private class Person {
        SObject record;
        /** Why Salesforce refuses the new Lead. */
        String refusal;

        Person(SObject record) {
            this.record = record;
        }
    }

    /** Returns one answer per capture, in the same order: null, or the reason why it has no person. */
    @InvocableMethod(
        label='Link captures to a person'
        description='Finds the Contact or the Lead with the same email, or creates a Lead (ADR-016).'
    )
    public static List<String> link(List<Id> captureIds) {
        Map<Id, Lead_Capture__c> captures = new Map<Id, Lead_Capture__c>(
            [
                SELECT First_Name__c, Last_Name__c, Email__c, Phone__c, Job_Title__c, Company__c, Rating__c, Event_Name__c
                FROM Lead_Capture__c
                WHERE Id IN :captureIds
                WITH SYSTEM_MODE
            ]
        );
        Map<String, List<Person>> peopleByEmail = findPeople(captures.values());
        Map<Id, Person> personByCapture = new Map<Id, Person>();
        List<Person> unknown = new List<Person>();
        for (Id captureId : captureIds) {
            Lead_Capture__c capture = captures.get(captureId);
            List<Person> people = peopleByEmail.get(capture.Email__c.toLowerCase());
            Person person = choose(people, capture);
            if (person == null) {
                // Known from now on: the next scan of this person in the same batch gets the same Lead.
                person = new Person(newLead(capture));
                people.add(person);
                unknown.add(person);
            }
            personByCapture.put(captureId, person);
        }
        create(unknown);
        return save(captureIds, captures, personByCapture);
    }

    /** Contacts before Leads, and the most recently modified first: the order in which a person is chosen. */
    private static Map<String, List<Person>> findPeople(List<Lead_Capture__c> captures) {
        Map<String, List<Person>> peopleByEmail = new Map<String, List<Person>>();
        for (Lead_Capture__c capture : captures) {
            peopleByEmail.put(capture.Email__c.toLowerCase(), new List<Person>());
        }
        Set<String> emails = peopleByEmail.keySet();
        for (Contact known : [
            SELECT FirstName, LastName, Email
            FROM Contact
            WHERE Email IN :emails
            WITH SYSTEM_MODE
            ORDER BY LastModifiedDate DESC
        ]) {
            peopleByEmail.get(known.Email.toLowerCase()).add(new Person(known));
        }
        for (Lead known : [
            SELECT FirstName, LastName, Email
            FROM Lead
            WHERE Email IN :emails AND IsConverted = FALSE
            WITH SYSTEM_MODE
            ORDER BY LastModifiedDate DESC
        ]) {
            peopleByEmail.get(known.Email.toLowerCase()).add(new Person(known));
        }
        return peopleByEmail;
    }

    /** The same name first, otherwise the first one with this email. Null when nobody has this email. */
    private static Person choose(List<Person> people, Lead_Capture__c capture) {
        for (Person person : people) {
            if (hasSameName(person, capture)) {
                return person;
            }
        }
        return people.isEmpty() ? null : people[0];
    }

    private static Boolean hasSameName(Person person, Lead_Capture__c capture) {
        return PersonName.isSame(
            capture.First_Name__c,
            capture.Last_Name__c,
            (String) person.record.get('FirstName'),
            (String) person.record.get('LastName')
        );
    }

    private static Lead newLead(Lead_Capture__c capture) {
        return new Lead(
            FirstName = capture.First_Name__c,
            LastName = capture.Last_Name__c,
            Email = capture.Email__c,
            Phone = capture.Phone__c,
            Title = capture.Job_Title__c,
            Company = String.isBlank(capture.Company__c) ? NO_COMPANY : capture.Company__c,
            Rating = capture.Rating__c?.toLowerCase().capitalize(),
            LeadSource = 'CaptureAnywhere',
            Description = 'Captured at ' + capture.Event_Name__c
        );
    }

    /** A Lead refused by a rule of the org does not block the others. */
    private static void create(List<Person> people) {
        List<Lead> leads = new List<Lead>();
        for (Person person : people) {
            leads.add((Lead) person.record);
        }
        Database.DMLOptions options = new Database.DMLOptions();
        options.optAllOrNone = false;
        // The email has just been checked: a duplicate rule that only warns must not stop the scan.
        options.duplicateRuleHeader.allowSave = true;
        // The org decides who follows the Lead. Without an active rule, the owner is the user of the hub.
        options.assignmentRuleHeader.useDefaultRule = true;
        List<Database.SaveResult> results = Database.insert(leads, options, AccessLevel.SYSTEM_MODE);
        for (Integer i = 0; i < results.size(); i++) {
            if (!results[i].isSuccess()) {
                people[i].refusal = 'The Lead cannot be created. ' + results[i].getErrors()[0].getMessage();
            }
        }
    }

    private static List<String> save(
        List<Id> captureIds,
        Map<Id, Lead_Capture__c> captures,
        Map<Id, Person> personByCapture
    ) {
        List<String> refusals = new List<String>();
        List<Lead_Capture__c> linked = new List<Lead_Capture__c>();
        for (Id captureId : captureIds) {
            Person person = personByCapture.get(captureId);
            refusals.add(person.refusal);
            if (person.refusal == null) {
                linked.add(
                    new Lead_Capture__c(
                        Id = captureId,
                        Contact__c = person.record instanceof Contact ? person.record.Id : null,
                        Lead__c = person.record instanceof Lead ? person.record.Id : null,
                        Name_Differs__c = !hasSameName(person, captures.get(captureId))
                    )
                );
            }
        }
        update as system linked;
        return refusals;
    }
}
