/** The only script that the app starts by its address: the one that keeps the app for the offline mode. */
export const SERVICE_WORKER_FILE = 'ngsw-worker.js';

/** Says yes to our service worker and refuses everything else: `null` makes the browser block the script. */
export const approveScript = (address: string): string | null =>
  address === SERVICE_WORKER_FILE ? address : null;

// TypeScript does not describe this recent part of the browsers yet.
declare global {
  interface Window {
    trustedTypes?: {
      createPolicy(name: string, rules: { createScriptURL: typeof approveScript }): unknown;
    };
  }
}

/**
 * Our security headers make the browser refuse any address of a script that nobody approved (`public/_headers`).
 * Angular does not approve its own service worker, so the app does it before it starts.
 */
export function approveServiceWorker(browser: Pick<Window, 'trustedTypes'>): void {
  // An older browser does not know this protection: there is nothing to approve.
  browser.trustedTypes?.createPolicy('default', { createScriptURL: approveScript });
}
