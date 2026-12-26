/**
 * CrmPort for Salesforce: writes Lead_Capture__c, up to 200 records per call (ADR-004, ADR-016).
 * Never imports another CRM package.
 */
package com.captureanywhere.hub.adapters.out.crm.salesforce;
