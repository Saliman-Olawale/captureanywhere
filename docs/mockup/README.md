# Clickable mockup (CA-71)

The mockup shows the MVP screens of the scan app and the web console before any code is written. It is the visual reference for the front-end stories (CA-72 and following).

- **Clickable version:** [CaptureAnywhere mockup](https://claude.ai/artifact/UGuZxDKRwczW9jmLUd8u6B) (Claude design canvas). The link works for people the owner has shared the canvas with. Use "Prototype" mode to click through the screens.
- **Screenshots:** [`screens/`](screens/), one PNG per screen, taken from the canvas.
- **Source:** [`source/`](source/), the canvas files (`*.dc.html` and `canvas.json`). They need the canvas runtime to render, so they are kept for history and diffs, not to be opened directly.

The example organisation is Acme Robotics; its leads go to HubSpot. Names, emails and figures are invented.

## Scan app (phone)

![Scan app overview](screens/00-overview-scan-app.png)

| # | Screen | What it shows | Jira |
|---|---|---|---|
| 1 | [Join the event](screens/01-join-event.png) | Invitation link verified, scanner types their name | CA-79, CA-19 |
| 2 | [Set up the device](screens/02-set-up-device.png) | Camera, persistent storage, add to home screen | CA-75 |
| 3 | [Home](screens/03-home.png) | Offline banner, counters, scan, type a contact, check-in | CA-32, CA-47 |
| 4 | [Scan](screens/04-scan.png) | Three tabs: vCard QR, business card (OCR, offline), manual entry | CA-22, CA-52, CA-24 |
| 5 | [Contact](screens/05-contact.png) | Fields read from the QR code or the card, checked before saving | CA-22, CA-24, CA-52 |
| 6 | [Qualify and consent](screens/06-qualify-consent.png) | Hot / warm / cold, questions, notes, consent (the "Interested in" list of the picture is not in the MVP) | CA-25, CA-26 |
| 7 | [Saved](screens/07-saved.png) | Lead stored encrypted on the phone, waiting for the network | CA-29 |
| 8 | [My leads](screens/08-my-leads.png) | List with sync status and filters | CA-27 |
| 9 | [Lead detail](screens/09-lead-detail.png) | Details and the lead's journey to the CRM | CA-27, CA-32 |
| 10 | [Sync](screens/10-sync.png) | Sync now, errors to fix, leads waiting | CA-30, CA-32, CA-34 |
| 11 | [Settings](screens/11-settings.png) | Name, organisation, language, data on this phone, leave the event | CA-78, CA-53 |
| 12 | [Check-in mode](screens/12-check-in.png) | Arrivals recorded offline, sent to the CRM as attendance | CA-43, CA-45 |

## Web console (computer)

| # | Screen | What it shows | Jira |
|---|---|---|---|
| 13 | [Sign in](screens/13-console-sign-in.png) | Magic link by email, no password | CA-83 |
| 14 | [Events](screens/14-console.png) | Events of the organisation, create an event | CA-17 |
| 14 | [Event detail](screens/14b-console-event.png) | Invitation link, leads, phones, CSV export, delivery to the CRM | CA-79, CA-47, CA-40, CA-80 |
| 14 | [Connected CRM](screens/14c-console-crm.png) | Which CRM receives the leads | CA-93 |

## V2 (not in the MVP)

| Screen | What it shows | Jira |
|---|---|---|
| [My stand](screens/v2-my-stand.png) | Events with stands: stand team, passes | CA-18, CA-67 |

## Updating the mockup

1. Change the canvas in Claude.
2. Take new screenshots of the changed screens and replace them in `screens/` (same file names).
3. Copy the changed canvas files into `source/`.
4. Open a pull request `docs(mockup): <change> (CA-xx)`.
