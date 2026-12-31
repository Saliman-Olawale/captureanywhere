/**
 * The hub writes captures, and the Flow links them to a person (ADR-016). The captures are written with the rights of
 * the hub; the results are read in system mode, because nobody has a right on the new fields without a permission set.
 */
@IsTest
private class LeadCaptureMatcherTest {
    @TestSetup
    static void createHubUser() {
        HubTestUser.create();
    }

    // TC-38-01, TC-38-06
    @IsTest
    static void linksToTheContact() {
        Contact jane = new Contact(FirstName = 'Jane', LastName = 'Doe', Email = 'jane@example.com');
        save(new List<SObject>{ jane });

        Lead_Capture__c capture = send(scan('Jane', 'Doe', 'JANE@EXAMPLE.COM'));

        assertLinked(capture, jane.Id, false);
        assertLeads(0);
    }

    // TC-38-02
    @IsTest
    static void prefersTheContactToTheLead() {
        Contact jane = new Contact(FirstName = 'Jane', LastName = 'Doe', Email = 'jane@example.com');
        save(new List<SObject>{ existingLead('Jane', 'Doe', 'jane@example.com'), jane });

        assertLinked(send(scan('Jane', 'Doe', 'jane@example.com')), jane.Id, false);
    }

    // TC-38-03
    @IsTest
    static void linksToTheLead() {
        Lead kofi = existingLead('Kofi', 'Mensah', 'kofi@example.com');
        save(new List<SObject>{ kofi });

        assertLinked(send(scan('Kofi', 'Mensah', 'kofi@example.com')), kofi.Id, false);
        assertLeads(1);
    }

    // TC-38-04
    @IsTest
    static void ignoresAConvertedLead() {
        Lead ama = existingLead('Ama', 'Owusu', 'ama@example.com');
        save(new List<SObject>{ ama });
        Database.LeadConvert conversion = new Database.LeadConvert();
        conversion.setLeadId(ama.Id);
        conversion.setDoNotCreateOpportunity(true);
        conversion.setConvertedStatus([SELECT MasterLabel FROM LeadStatus WHERE IsConverted = TRUE LIMIT 1].MasterLabel);
        Id contactId = Database.convertLead(conversion).getContactId();

        assertLinked(send(scan('Ama', 'Owusu', 'ama@example.com')), contactId, false);
    }

    // TC-38-05
    @IsTest
    static void createsTheLeadOfAnUnknownPerson() {
        Lead_Capture__c capture = scan('Awa', 'Diop', 'new@example.com');
        capture.Company__c = 'Northwind Labs';
        capture.Job_Title__c = 'Buyer';
        capture.Phone__c = '+1 202 555 0143';
        capture.Rating__c = 'HOT';

        capture = send(capture);

        Lead awa = onlyLead();
        assertLinked(capture, awa.Id, false);
        Assert.areEqual('Awa Diop', awa.FirstName + ' ' + awa.LastName);
        Assert.areEqual('new@example.com', awa.Email);
        Assert.areEqual('Northwind Labs', awa.Company);
        Assert.areEqual('Buyer', awa.Title);
        Assert.areEqual('+1 202 555 0143', awa.Phone);
        Assert.areEqual('Hot', awa.Rating);
        Assert.areEqual('CaptureAnywhere', awa.LeadSource);
        Assert.areEqual('Captured at Roadshow Abidjan', awa.Description);
    }

    // TC-38-08
    @IsTest
    static void choosesTheContactModifiedLast() {
        Contact first = new Contact(FirstName = 'Jane', LastName = 'Doe', Email = 'dup@example.com');
        Contact last = new Contact(FirstName = 'Jane', LastName = 'Doe', Email = 'dup@example.com');
        save(new List<SObject>{ first, last });
        modifyLater(last);

        assertLinked(send(scan('Jane', 'Doe', 'dup@example.com')), last.Id, false);
        assertLeads(0);
    }

    // TC-38-09
    @IsTest
    static void choosesTheLeadModifiedLast() {
        Lead first = existingLead('Jane', 'Doe', 'dup@example.com');
        Lead last = existingLead('Jane', 'Doe', 'dup@example.com');
        save(new List<SObject>{ first, last });
        modifyLater(last);

        assertLinked(send(scan('Jane', 'Doe', 'dup@example.com')), last.Id, false);
        assertLeads(2);
    }

    // TC-38-11, TC-38-21
    @IsTest
    static void createsALeadWithoutCompanyAndPhone() {
        send(scan('Awa', 'Diop', 'new@example.com'));

        Lead awa = onlyLead();
        Assert.areEqual('[Not provided]', awa.Company);
        Assert.isNull(awa.Phone);
    }

    // TC-38-12
    @IsTest
    static void createsOneLeadForTwoScansOfOneBatch() {
        List<Lead_Capture__c> captures = send(
            new List<Lead_Capture__c>{
                scan('Awa', 'Diop', 'twice@example.com'),
                scan('Awa', 'Diop', 'twice@example.com')
            }
        );

        Id leadId = onlyLead().Id;
        assertLinked(captures[0], leadId, false);
        assertLinked(captures[1], leadId, false);
    }

    // TC-38-18, TC-38-19
    @IsTest
    static void createsOneLeadForTwoBatches() {
        Lead_Capture__c first = send(scan('Awa', 'Diop', 'awa@example.com'));
        Lead_Capture__c atAnotherEvent = scan('Awa', 'Diop', 'awa@example.com');
        atAnotherEvent.Event_Name__c = 'Open day Lomé';
        atAnotherEvent.Phone__c = '+1 202 555 0143';

        Lead_Capture__c second = send(atAnotherEvent);

        Id leadId = onlyLead().Id;
        assertLinked(first, leadId, false);
        assertLinked(second, leadId, false);
    }

    // TC-38-14
    @IsTest
    static void keepsThePersonOfAnEditedCapture() {
        Lead_Capture__c capture = scan('Awa', 'Diop', 'awa@example.com');
        send(capture);
        Id leadId = onlyLead().Id;
        Lead_Capture__c edited = scan('Awa', 'Diop', 'awa.diop@example.com');
        edited.Client_Capture_Id__c = capture.Client_Capture_Id__c;

        assertLinked(send(edited), leadId, false);
        assertLeads(1);
    }

    // TC-38-20
    @IsTest
    static void createsTwoLeadsForTwoEmails() {
        send(
            new List<Lead_Capture__c>{
                scan('Jane', 'Doe', 'jane.a@example.com'),
                scan('Jane', 'Doe', 'jane.b@example.com')
            }
        );

        assertLeads(2);
    }

    // TC-38-22
    @IsTest
    static void flagsAnotherNameOnASharedAddress() {
        Lead jane = existingLead('Jane', 'Doe', 'info@example.com');
        Contact ama = new Contact(FirstName = 'Ama', LastName = 'Owusu', Email = 'contact@example.com');
        save(new List<SObject>{ jane, ama });

        List<Lead_Capture__c> captures = send(
            new List<Lead_Capture__c>{
                scan('Kofi', 'Mensah', 'info@example.com'),
                scan('Kofi', 'Mensah', 'contact@example.com')
            }
        );

        assertLinked(captures[0], jane.Id, true);
        assertLinked(captures[1], ama.Id, true);
        Assert.areEqual('Mensah', captures[0].Last_Name__c, 'The scan keeps its own name');
        Assert.areEqual('Doe', onlyLead().LastName, 'The existing Lead is not changed');
    }

    // TC-38-23, TC-38-24
    @IsTest
    static void recognisesANameWrittenDifferently() {
        Lead jose = existingLead('José', 'Doe', 'jose@example.com');
        Contact doe = new Contact(LastName = 'Doe', Email = 'doe@example.com');
        save(new List<SObject>{ jose, doe });

        List<Lead_Capture__c> captures = send(
            new List<Lead_Capture__c>{
                scan('jose', 'DOE', 'jose@example.com'),
                scan(' José ', ' Doe ', 'jose@example.com'),
                scan('Jane', 'Doe', 'doe@example.com')
            }
        );

        assertLinked(captures[0], jose.Id, false);
        assertLinked(captures[1], jose.Id, false);
        assertLinked(captures[2], doe.Id, false);
    }

    // TC-38-25
    @IsTest
    static void prefersTheSameNameToTheContact() {
        Lead kofi = existingLead('Kofi', 'Mensah', 'info@example.com');
        Contact jane = new Contact(FirstName = 'Jane', LastName = 'Doe', Email = 'info@example.com');
        save(new List<SObject>{ kofi, jane });

        assertLinked(send(scan('Kofi', 'Mensah', 'info@example.com')), kofi.Id, false);
    }

    // TC-38-26
    @IsTest
    static void createsTheLeadOfACheckIn() {
        Lead_Capture__c checkIn = scan('Awa', 'Diop', 'new@example.com');
        checkIn.Capture_Type__c = 'CHECK_IN';

        checkIn = send(checkIn);

        assertLinked(checkIn, onlyLead().Id, false);
        Assert.isFalse(checkIn.Consent__c);
        Assert.isNull(checkIn.Consent_At__c, 'The question was not asked');
    }

    // A rule of the org can refuse a Lead: here, the last name is missing.
    @IsTest
    static void refusesOnlyTheCaptureWhoseLeadIsRefused() {
        List<Lead_Capture__c> captures = new List<Lead_Capture__c>{
            scan('Awa', null, 'awa@example.com'),
            scan('Kofi', 'Mensah', 'kofi@example.com')
        };

        List<Database.UpsertResult> results;
        System.runAs(HubTestUser.get()) {
            results = Database.upsert(captures, Lead_Capture__c.Client_Capture_Id__c, false);
        }

        Assert.isFalse(results[0].isSuccess());
        Assert.areEqual(StatusCode.FIELD_CUSTOM_VALIDATION_EXCEPTION, results[0].getErrors()[0].getStatusCode());
        Assert.isTrue(results[0].getErrors()[0].getMessage().contains('The Lead cannot be created'));
        Assert.isTrue(results[1].isSuccess(), 'The other capture is saved');
        Assert.areEqual('Mensah', onlyLead().LastName);
    }

    // TC-38-13
    @IsTest
    static void linksTwoHundredCapturesAtOnce() {
        List<SObject> known = new List<SObject>();
        List<Lead_Capture__c> captures = new List<Lead_Capture__c>();
        for (Integer i = 0; i < 200; i++) {
            String email = 'person' + i + '@example.com';
            if (i < 60) {
                known.add(new Contact(FirstName = 'Jane', LastName = 'Doe ' + i, Email = email));
            } else if (i < 120) {
                known.add(existingLead('Jane', 'Doe ' + i, email));
            }
            captures.add(scan('Jane', 'Doe ' + i, email));
        }
        save(known);

        Test.startTest();
        captures = send(captures);
        Test.stopTest();

        assertLeads(140);
        for (Integer i = 0; i < 200; i++) {
            Assert.areEqual(i < 60, captures[i].Contact__c != null, 'Contact of the capture ' + i);
            Assert.areEqual(i >= 60, captures[i].Lead__c != null, 'Lead of the capture ' + i);
            if (i < 120) {
                assertLinked(captures[i], known[i].Id, false);
            }
        }
    }

    private static Lead_Capture__c scan(String firstName, String lastName, String email) {
        return new Lead_Capture__c(
            Client_Capture_Id__c = UUID.randomUUID().toString(),
            Capture_Type__c = 'LEAD',
            Source_Format__c = 'QR_VCARD',
            First_Name__c = firstName,
            Last_Name__c = lastName,
            Email__c = email,
            Event_Name__c = 'Roadshow Abidjan'
        );
    }

    private static Lead existingLead(String firstName, String lastName, String email) {
        return new Lead(FirstName = firstName, LastName = lastName, Email = email, Company = 'Contoso');
    }

    /** The duplicate rules of the org stay active: they only warn. */
    private static void save(List<SObject> records) {
        Database.DMLOptions options = new Database.DMLOptions();
        options.duplicateRuleHeader.allowSave = true;
        options.optAllOrNone = true;
        Database.insert(records, options);
    }

    private static Lead_Capture__c send(Lead_Capture__c capture) {
        return send(new List<Lead_Capture__c>{ capture })[0];
    }

    /** Like the hub: an upsert with its own rights. Returns the captures as they are in the database. */
    private static List<Lead_Capture__c> send(List<Lead_Capture__c> captures) {
        System.runAs(HubTestUser.get()) {
            upsert captures Client_Capture_Id__c;
        }
        Map<Id, Lead_Capture__c> saved = new Map<Id, Lead_Capture__c>(
            [
                SELECT Last_Name__c, Contact__c, Lead__c, Name_Differs__c, Consent__c, Consent_At__c
                FROM Lead_Capture__c
                WHERE Id IN :captures
                WITH SYSTEM_MODE
            ]
        );
        List<Lead_Capture__c> inOrder = new List<Lead_Capture__c>();
        for (Lead_Capture__c capture : captures) {
            inOrder.add(saved.get(capture.Id));
        }
        return inOrder;
    }

    /** The date of the last change is precise to the second. */
    private static void modifyLater(SObject record) {
        Long later = System.currentTimeMillis() + 1100;
        while (System.currentTimeMillis() < later) {
            continue;
        }
        update record;
    }

    private static Lead onlyLead() {
        return [
            SELECT FirstName, LastName, Email, Company, Title, Phone, Rating, LeadSource, Description
            FROM Lead
            WHERE IsConverted = FALSE
        ];
    }

    private static void assertLeads(Integer expected) {
        Assert.areEqual(expected, [SELECT COUNT() FROM Lead]);
    }

    private static void assertLinked(Lead_Capture__c capture, Id personId, Boolean nameDiffers) {
        Assert.areEqual(personId, capture.Contact__c ?? capture.Lead__c);
        Assert.areEqual(nameDiffers, capture.Name_Differs__c);
    }
}
