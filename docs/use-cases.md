# Use cases

Who does what with CaptureAnywhere. The **MVP** is what we build in sprints S1 to S5. **V2** is developed only if time allows; it is labelled `V2` in Jira.

**How to read the diagrams**

- White box with a bold border = actor (a person or an outside system).
- Pill-shaped box = use case.
- MVP use cases: blue, solid border, solid line.
- V2 use cases: grey, dashed border, dotted line. They only appear in section 3.

## 1. Actors

| Actor | Who | Tool |
|---|---|---|
| Administrator | Marketing or event manager of a customer organisation | Web console |
| Scanner | Colleague who captures leads at the event | Scan app (PWA) on their phone |
| Reception staff | Person at the entrance who records arrivals | Scan app in check-in mode |
| Salesforce user | Salesforce customer working in their own org | Salesforce (Campaign, reports) |
| CaptureAnywhere team | Us, during the pilots | Hub configuration |
| CRM | Salesforce, HubSpot or CSV file of the organisation | Outside system |
| Email service | Sends magic links | Outside system |

## 2. MVP use cases

### 2.1 Administrator (web console)

```mermaid
flowchart LR
  ADM(["Administrator"])
  MAIL(["Email service"])
  CRM(["CRM"])
  subgraph MVP["CaptureAnywhere: web console (MVP)"]
    direction TB
    U1(["Sign in with a magic link"])
    U2(["Create an event"])
    U3(["Share or replace the invitation link"])
    U4(["Follow the event's leads"])
    U5(["Export leads to CSV"])
    U6(["Revoke a lost phone"])
    U7(["See which CRM is connected"])
  end
  ADM --- U1
  ADM --- U2
  ADM --- U3
  ADM --- U4
  ADM --- U5
  ADM --- U6
  ADM --- U7
  U1 --- MAIL
  classDef actor fill:#ffffff,stroke:#333333,stroke-width:2px,font-weight:bold
  class ADM,MAIL,CRM actor
  classDef mvp fill:#e3eefc,stroke:#1f5fbf,stroke-width:1.5px,color:#0b2a55
  class U1,U2,U3,U4,U5,U6,U7 mvp
  style MVP fill:#f5f9ff,stroke:#1f5fbf,stroke-width:2px
```

### 2.2 Scanner (scan app)

```mermaid
flowchart LR
  SC(["Scanner"])
  CRM(["CRM"])
  subgraph MVP["CaptureAnywhere: scan app (MVP)"]
    direction TB
    S1(["Join the event with the invitation link"])
    S2(["Prepare the phone: camera, storage, install"])
    S3(["Scan a vCard QR code"])
    S4(["Read a business card (OCR, offline)"])
    S5(["Type a contact by hand"])
    S6(["Qualify the lead"])
    S7(["Record consent"])
    S8(["View and correct my leads"])
    S9(["Sync leads (automatic or button)"])
    S10(["Leave the event"])
  end
  SC --- S1
  SC --- S2
  SC --- S3
  SC --- S4
  SC --- S5
  SC --- S6
  SC --- S7
  SC --- S8
  SC --- S9
  SC --- S10
  S9 --- CRM
  classDef actor fill:#ffffff,stroke:#333333,stroke-width:2px,font-weight:bold
  class SC,CRM actor
  classDef mvp fill:#e3eefc,stroke:#1f5fbf,stroke-width:1.5px,color:#0b2a55
  class S1,S2,S3,S4,S5,S6,S7,S8,S9,S10 mvp
  style MVP fill:#f5f9ff,stroke:#1f5fbf,stroke-width:2px
```

Capture works offline: leads wait in the encrypted queue on the phone until the network comes back.

### 2.3 Reception staff, Salesforce user and CaptureAnywhere team

```mermaid
flowchart LR
  REC(["Reception staff"])
  SFU(["Salesforce user"])
  TEAM(["CaptureAnywhere team"])
  CRM(["CRM"])
  subgraph MVP["CaptureAnywhere (MVP)"]
    direction TB
    R1(["Check in an attendee, even offline"])
    F1(["Send a Campaign to the scanners<br/>(button on the Campaign)"])
    F2(["Follow the event in a Salesforce dashboard"])
    T1(["Open a pilot organisation"])
    T2(["Connect the organisation's CRM"])
    T3(["Create the organisation's API key"])
  end
  REC --- R1
  SFU --- F1
  SFU --- F2
  TEAM --- T1
  TEAM --- T2
  TEAM --- T3
  R1 --- CRM
  T2 --- CRM
  classDef actor fill:#ffffff,stroke:#333333,stroke-width:2px,font-weight:bold
  class REC,SFU,TEAM,CRM actor
  classDef mvp fill:#e3eefc,stroke:#1f5fbf,stroke-width:1.5px,color:#0b2a55
  class R1,F1,F2,T1,T2,T3 mvp
  style MVP fill:#f5f9ff,stroke:#1f5fbf,stroke-width:2px
```

## 3. V2 use cases (if time allows)

```mermaid
flowchart LR
  ADM(["Administrator"])
  SC(["Scanner"])
  REC(["Reception staff"])
  SFU(["Salesforce user"])
  subgraph V2["CaptureAnywhere: V2, if time allows"]
    direction TB
    V1(["Invite stands to an event"])
    V2a(["Manage the event licence and stand passes"])
    V3(["Configure the qualification form"])
    V4(["Import the attendee list"])
    V5(["Measure a stand's ROI"])
    V6(["Sign in with a passkey, Salesforce or Google"])
    V7(["Connect a CRM without our help"])
    V8(["Scan an EventSpark badge"])
    V9(["Get a duplicate alert on the stand"])
    V10(["Update the EventSpark Delegate"])
    V11(["Register a walk-in"])
    V12(["Draft a follow-up with Agentforce"])
    V13(["See an AI priority score"])
    V14(["Read the audit log"])
    V15(["Erase a person's data on request"])
  end
  ADM -.- V1
  ADM -.- V2a
  ADM -.- V3
  ADM -.- V4
  ADM -.- V5
  ADM -.- V6
  ADM -.- V7
  ADM -.- V14
  ADM -.- V15
  SC -.- V8
  SC -.- V9
  REC -.- V10
  REC -.- V11
  SFU -.- V12
  SFU -.- V13
  classDef v2 fill:#f2f2f2,stroke:#8a8a8a,stroke-dasharray:5 5,color:#555
  class V1,V2a,V3,V4,V5,V6,V7,V8,V9,V10,V11,V12,V13,V14,V15 v2
  style V2 fill:#fafafa,stroke:#8a8a8a,stroke-dasharray:5 5
  classDef actor fill:#ffffff,stroke:#333333,stroke-width:2px,font-weight:bold
  class ADM,SC,REC,SFU actor
```

## 4. Use cases and Jira stories

| Use case | Actor | Scope | Jira |
|---|---|---|---|
| Sign in with a magic link | Administrator | MVP | CA-83 |
| Create an event | Administrator | MVP | CA-17 |
| Share or replace the invitation link | Administrator | MVP | CA-79 |
| Follow the event's leads | Administrator | MVP | CA-47 |
| Export leads to CSV | Administrator | MVP | CA-40 |
| Revoke a lost phone | Administrator | MVP | CA-80 |
| See which CRM is connected | Administrator | MVP | CA-83 |
| Join the event with the invitation link | Scanner | MVP | CA-79, CA-19 |
| Prepare the phone | Scanner | MVP | CA-75 |
| Scan a vCard QR code | Scanner | MVP | CA-22 |
| Read a business card (OCR, offline) | Scanner | MVP | CA-52 |
| Type a contact by hand | Scanner | MVP | CA-24 |
| Qualify the lead | Scanner | MVP | CA-25 |
| Record consent | Scanner | MVP | CA-26 |
| View and correct my leads | Scanner | MVP | CA-27 |
| Sync leads | Scanner | MVP | CA-29, CA-30, CA-32, CA-34 |
| Leave the event | Scanner | MVP | CA-78 |
| Check in an attendee, even offline | Reception staff | MVP | CA-43, CA-45 |
| Send a Campaign to the scanners | Salesforce user | MVP | CA-96, CA-95 |
| Follow the event in a Salesforce dashboard | Salesforce user | MVP | CA-48 |
| Open a pilot organisation, connect its CRM | CaptureAnywhere team | MVP | CA-93 |
| Create the organisation's API key | CaptureAnywhere team | MVP | CA-95 |
| Invite stands to an event | Administrator | V2 | CA-18 |
| Manage the event licence and stand passes | Administrator | V2 | CA-67 |
| Configure the qualification form | Administrator | V2 | CA-20 |
| Import the attendee list | Administrator | V2 | CA-21 |
| Measure a stand's ROI | Administrator | V2 | CA-49 |
| Sign in with a passkey, Salesforce or Google | Administrator | V2 | not in the backlog yet |
| Connect a CRM without our help | Administrator | V2 | not in the backlog yet |
| Read the audit log | Administrator | V2 | CA-54 |
| Erase a person's data on request | Administrator | V2 | CA-55 |
| Scan an EventSpark badge | Scanner | V2 | CA-23 |
| Get a duplicate alert on the stand | Scanner | V2 | CA-28 |
| Update the EventSpark Delegate | Reception staff | V2 | CA-44 |
| Register a walk-in | Reception staff | V2 | CA-46 |
| Draft a follow-up with Agentforce | Salesforce user | V2 | CA-50 |
| See an AI priority score | Salesforce user | V2 | CA-51 |
