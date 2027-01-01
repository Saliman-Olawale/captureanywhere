# ADR-012: Read business cards on the phone, offline, with Tesseract.js

- **Status:** Accepted
- **Date:** 2026-12-08 (amended on 2026-12-31: download on request)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-99 (story CA-52)

## Context

Many contacts at events still hand out paper business cards. Business card reading is in the MVP (CA-52) and **must work without network**, like the rest of capture. The photo must not be kept (minimisation), there is no budget, and the scanner always checks the result before saving.

## Options

1. **Tesseract.js** (WebAssembly port of Tesseract, Apache-2.0) in a Web Worker of the scan app.
   - Pros: free; offline once its files are cached; active project.
   - Cons: average accuracy on stylised cards; a few megabytes to download once.
2. **tesseract-wasm** (BSD-2) — Pros: smaller. Cons: smaller community, less frequent releases.
3. **Commercial offline SDKs** (Scanbot, Dynamsoft) — Pros: better accuracy. Cons: paid licence after a short trial; vendor lock-in.
4. **OCR in the hub** (Tesseract through Tess4J in Spring Boot) or **cloud OCR** (Google Cloud Vision, Azure Document Intelligence) — Pros: no work on the phone; cloud services are the most accurate. Cons: the photo must travel to a server, so it **needs the network**, which is the opposite of the need; Azure's business card model is deprecated from v4.0.
5. **Browser `TextDetector`** (Shape Detection API) — Cons: behind a flag, not available on iPhone.

## Decision

We choose **Option 1: Tesseract.js in the scan app**, behind an `OcrService` interface, so that the engine can be swapped later. The hub does no OCR: it receives the fields, like for a vCard or a manual entry.

- The worker, the WebAssembly core and the language data (English and French) are **served by our own site and cached by the service worker**, never loaded from a CDN, so OCR works in airplane mode.
- These files are downloaded **on request, from the screen that prepares the phone** (CA-75), so that the first opening stays light. Without them, a phone offline offers manual entry.
- The photo stays in memory, is read, then dropped. It is never written to IndexedDB or sent to the hub.
- Simple rules turn the text into fields: email, phone and website by pattern; name, job title and company suggested from the position and size of the lines.
- The contact screen always shows the fields for checking before saving.

## Consequences

- **Positive:** free; offline; no image leaves the phone; the engine can be swapped.
- **Negative:** accuracy is lower than cloud services, so stylised or dark cards need manual correction. The first download of the OCR files must happen online, while preparing the phone (CA-75).
- **Follow-up:** CA-52 (OCR screen); a test set of about 20 real cards, with a target set after the first measure (for example: email read correctly); performance check on a mid-range Android phone and an iPhone (CA-88).

## References

- Tesseract.js (Apache-2.0): https://github.com/naptha/tesseract.js
- tesseract-wasm (BSD-2-Clause): https://www.npmjs.com/package/tesseract-wasm
- Tess4J, Java wrapper for Tesseract (Apache-2.0): https://github.com/nguyenq/tess4j
- Azure Document Intelligence, business card model: https://learn.microsoft.com/azure/ai-services/document-intelligence/concept-business-card
- ADR-005, ADR-009.
