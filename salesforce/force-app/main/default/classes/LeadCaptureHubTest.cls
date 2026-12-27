/**
 * What the hub can and cannot do with Lead_Capture__c (ADR-004, ADR-016).
 * Every test runs in user mode, as a user whose only rights come from the Hub_Integration permission set.
 */
@IsTest
private class LeadCaptureHubTest {
    private static final String CAPTURE_ID = '3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21';
    private static final String HUB_ALIAS = 'hubtest';

    @TestSetup
    static void createHubUser() {
        Profile minimumAccess = [SELECT Id FROM Profile WHERE Name = 'Minimum Access - Salesforce'];
        User hub = new User(
            Alias = HUB_ALIAS,
            LastName = 'Hub Test',
            Email = 'hub.test@example.com',
            Username = 'hub.test.' + Datetime.now().getTime() + '@example.com',
            ProfileId = minimumAccess.Id,
            TimeZoneSidKey = 'GMT',
            LocaleSidKey = 'en_US',
            LanguageLocaleKey = 'en_US',
            EmailEncodingKey = 'UTF-8'
        );
        insert hub;
        PermissionSet hubIntegration = [SELECT Id FROM PermissionSet WHERE Name = 'Hub_Integration'];
        insert new PermissionSetAssignment(AssigneeId = hub.Id, PermissionSetId = hubIntegration.Id);
    }

    // TC-36-04
    @IsTest
    static void sameIdIsRefused() {
        System.runAs(hubUser()) {
            insert newCapture(CAPTURE_ID);

            Database.SaveResult second = Database.insert(newCapture(CAPTURE_ID), false);

            assertDuplicate(second);
        }
    }

    // TC-36-05
    @IsTest
    static void sameIdInUpperCaseIsRefused() {
        System.runAs(hubUser()) {
            insert newCapture(CAPTURE_ID);

            Database.SaveResult second = Database.insert(newCapture(CAPTURE_ID.toUpperCase()), false);

            assertDuplicate(second);
        }
    }

    // The same person can be scanned twice: only the capture id is unique.
    @IsTest
    static void twoScansOfTheSamePersonAreAccepted() {
        System.runAs(hubUser()) {
            insert newCapture(CAPTURE_ID);
            insert newCapture('b7a1d0c2-1f43-4a0e-8d59-52c0a7e4f618');

            Assert.areEqual(2, [SELECT COUNT() FROM Lead_Capture__c WHERE Email__c = 'jane.doe@example.com']);
        }
    }

    @IsTest
    static void upsertCreatesThenUpdates() {
        System.runAs(hubUser()) {
            Schema.SObjectField key = Lead_Capture__c.Client_Capture_Id__c;

            Database.UpsertResult first = Database.upsert(newCapture(CAPTURE_ID), key);
            Lead_Capture__c resent = newCapture(CAPTURE_ID);
            resent.Notes__c = 'Corrected on the phone';
            Database.UpsertResult second = Database.upsert(resent, key);

            Assert.isTrue(first.isCreated(), 'The first upsert creates the record');
            Assert.isFalse(second.isCreated(), 'The second upsert updates it');
            Assert.areEqual(first.getId(), second.getId());
            Lead_Capture__c saved = [SELECT Notes__c FROM Lead_Capture__c WHERE Id = :first.getId()];
            Assert.areEqual('Corrected on the phone', saved.Notes__c);
        }
    }

    // Name_Differs__c belongs to the automation (ADR-016).
    @IsTest
    static void hubCannotTickNameDiffers() {
        System.runAs(hubUser()) {
            Lead_Capture__c capture = newCapture(CAPTURE_ID);
            capture.Name_Differs__c = true;
            Exception refusal;

            try {
                insert capture;
            } catch (Exception e) {
                refusal = e;
            }

            Assert.isNotNull(refusal, 'The hub must not write Name_Differs__c');
        }
    }

    @IsTest
    static void hubCannotDeleteACapture() {
        System.runAs(hubUser()) {
            Lead_Capture__c capture = newCapture(CAPTURE_ID);
            insert capture;
            Exception refusal;

            try {
                delete capture;
            } catch (Exception e) {
                refusal = e;
            }

            Assert.isNotNull(refusal, 'The hub must not delete a scan');
            Assert.areEqual(1, [SELECT COUNT() FROM Lead_Capture__c]);
        }
    }

    private static User hubUser() {
        return [SELECT Id FROM User WHERE Alias = :HUB_ALIAS AND LastName = 'Hub Test'];
    }

    private static Lead_Capture__c newCapture(String captureId) {
        return new Lead_Capture__c(
            Client_Capture_Id__c = captureId,
            Capture_Type__c = 'LEAD',
            Source_Format__c = 'QR_VCARD',
            First_Name__c = 'Jane',
            Last_Name__c = 'Doe',
            Email__c = 'jane.doe@example.com'
        );
    }

    private static void assertDuplicate(Database.SaveResult result) {
        Assert.isFalse(result.isSuccess(), 'The second record must be refused');
        Assert.areEqual(StatusCode.DUPLICATE_VALUE, result.getErrors()[0].getStatusCode());
    }
}
