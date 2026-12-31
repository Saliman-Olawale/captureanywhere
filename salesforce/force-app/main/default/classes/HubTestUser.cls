/** A user whose only rights come from the Hub_Integration permission set, like the integration user of the hub. */
@IsTest
public class HubTestUser {
    private static final String LAST_NAME = 'Hub Test';

    /** To call in @TestSetup. */
    public static void create() {
        Profile minimumAccess = [SELECT Id FROM Profile WHERE Name = 'Minimum Access - Salesforce'];
        User hub = new User(
            Alias = 'hubtest',
            LastName = LAST_NAME,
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

    public static User get() {
        return [SELECT Id FROM User WHERE LastName = :LAST_NAME AND Alias = 'hubtest'];
    }
}
