/**
 * CrmPort for organisations without a connected CRM: calls no API and answers READY_TO_EXPORT
 * (ADR-014, CA-40). Never imports another CRM package.
 */
package com.captureanywhere.hub.adapters.out.crm.csv;
