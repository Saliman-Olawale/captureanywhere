package com.captureanywhere.hub.adapters.out.crm.salesforce;

import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.Qualification;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Our capture, written with the fields of Lead_Capture__c (CA-36). */
final class LeadCaptureRecord {

    static final String OBJECT = "Lead_Capture__c";
    static final String EXTERNAL_ID = "Client_Capture_Id__c";

    /** To show the person which field Salesforce refuses, with the names of our API contract. */
    private static final Map<String, String> CONTRACT_NAMES = Map.of(
            "First_Name__c", "contact.firstName",
            "Last_Name__c", "contact.lastName",
            "Company__c", "contact.company",
            "Job_Title__c", "contact.jobTitle",
            "Email__c", "contact.email",
            "Phone__c", "contact.phone",
            "Rating__c", "qualification.rating",
            "Answers__c", "qualification.answers",
            "Notes__c", "qualification.notes");

    private LeadCaptureRecord() {
    }

    /** Every field is sent, even without a value: a phone number removed by an edit is removed in Salesforce too. */
    static Map<String, Object> of(Capture capture) {
        Contact contact = capture.contact();
        Qualification qualification = capture.qualification();
        Consent consent = capture.consent(); // null for a check-in: the question was not asked

        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("attributes", Map.of("type", OBJECT));
        fields.put(EXTERNAL_ID, capture.clientCaptureId());
        fields.put("Capture_Type__c", capture.type());
        fields.put("Source_Format__c", capture.source());
        fields.put("Captured_At__c", capture.capturedAt());
        fields.put("Event_Id__c", capture.event().id());
        fields.put("Event_Name__c", capture.event().name());
        fields.put("Scanner_Name__c", capture.scanner().name());
        fields.put("First_Name__c", contact.firstName());
        fields.put("Last_Name__c", contact.lastName());
        fields.put("Company__c", contact.company());
        fields.put("Job_Title__c", contact.jobTitle());
        fields.put("Email__c", contact.email());
        fields.put("Phone__c", contact.phone());
        fields.put("Rating__c", qualification.rating());
        fields.put("Answers__c", answers(qualification.answers()));
        fields.put("Notes__c", qualification.notes());
        fields.put("Consent__c", consent != null && consent.given());
        fields.put("Consent_At__c", consent == null ? null : consent.recordedAt());
        fields.put("Consent_Version__c", consent == null ? null : consent.textVersion());
        return fields;
    }

    /** Null for a field that the person cannot correct. */
    static String contractName(String salesforceField) {
        return CONTRACT_NAMES.get(salesforceField);
    }

    private static String answers(List<Answer> answers) {
        return answers.isEmpty() ? null : answers.stream()
                .map(answer -> answer.question() + "=" + answer.answer())
                .collect(Collectors.joining("; "));
    }
}
