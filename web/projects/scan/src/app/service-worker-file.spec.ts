import { approveScript, approveServiceWorker, SERVICE_WORKER_FILE } from './service-worker-file';

describe('service worker file', () => {
  it('TC-86-04 approves our service worker only', () => {
    expect(approveScript(SERVICE_WORKER_FILE)).toBe(SERVICE_WORKER_FILE);
    for (const address of [
      '',
      'other.js',
      'https://example.com/ngsw-worker.js',
      'data:text/javascript,',
    ]) {
      expect(approveScript(address)).toBeNull();
    }
  });

  it('TC-86-04 gives this rule to the browser', () => {
    const createPolicy = vi.fn();

    approveServiceWorker({ trustedTypes: { createPolicy } });

    expect(createPolicy).toHaveBeenCalledWith('default', { createScriptURL: approveScript });
  });

  it('TC-86-05 starts on a browser that does not know this protection', () => {
    expect(() => approveServiceWorker({})).not.toThrow();
  });
});
