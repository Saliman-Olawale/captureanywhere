@IsTest
private class PersonNameTest {
    // TC-38-23
    @IsTest
    static void ignoresCaseAccentsAndSpaces() {
        Assert.isTrue(PersonName.isSame('jose', 'DOE', 'José', 'Doe'));
        Assert.isTrue(PersonName.isSame(' José ', ' Doe  Smith', 'José', 'Doe Smith'));
        Assert.isTrue(PersonName.isSame('Olawalé', 'Adébáyọ̀', 'Olawale', 'Adebayo'));
    }

    // TC-38-24
    @IsTest
    static void lastNameIsEnoughWithoutAFirstName() {
        Assert.isTrue(PersonName.isSame('Jane', 'Doe', null, 'Doe'));
        Assert.isFalse(PersonName.isSame('Jane', 'Doe', null, 'Mensah'));
    }

    @IsTest
    static void seesAnotherPerson() {
        Assert.isFalse(PersonName.isSame('Kofi', 'Doe', 'Jane', 'Doe'));
        Assert.isFalse(PersonName.isSame('Jane', 'Mensah', 'Jane', 'Doe'));
        Assert.isFalse(PersonName.isSame(null, 'Doe', 'Jane', 'Doe'));
    }
}
