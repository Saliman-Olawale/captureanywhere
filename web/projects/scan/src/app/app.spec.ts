import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { Session } from './session';

describe('Scan app', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
  });

  afterEach(() => vi.restoreAllMocks());

  const address = () => TestBed.inject(Router).url;
  const title = (harness: RouterTestingHarness) =>
    harness.routeNativeElement?.querySelector('h1')?.textContent;

  describe('without a session', () => {
    for (const url of ['/', '/leads', '/check-in', '/capture/1/contact']) {
      it(`TC-72-01, TC-72-02 ${url} opens the Join screen`, async () => {
        await RouterTestingHarness.create(url);

        expect(address()).toBe('/join');
      });
    }

    it('keeps the test session when the app opens again', async () => {
      const harness = await RouterTestingHarness.create('/join');

      harness.routeNativeElement?.querySelector('button')?.click();
      await harness.fixture.whenStable();
      expect(address()).toBe('/setup');

      TestBed.resetTestingModule();
      TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
      await RouterTestingHarness.create('/');
      expect(address()).toBe('/home');
    });
  });

  describe('with a session', () => {
    beforeEach(() => TestBed.inject(Session).start());

    it('TC-72-04 opens the home screen', async () => {
      const harness = await RouterTestingHarness.create('/');

      expect(address()).toBe('/home');
      expect(title(harness)).toBe('No leads yet');
    });

    it('TC-72-03 opens the home screen offline, without calling the hub', async () => {
      vi.spyOn(navigator, 'onLine', 'get').mockReturnValue(false);
      const call = vi.spyOn(globalThis, 'fetch');

      const harness = await RouterTestingHarness.create('/');

      expect(harness.routeNativeElement?.textContent).toContain('Offline.');
      expect(call).not.toHaveBeenCalled();
    });

    it('TC-72-05 goes back to the Join screen once the phone is revoked', async () => {
      const harness = await RouterTestingHarness.create('/home');

      TestBed.inject(Session).end();
      await harness.navigateByUrl('/leads');

      expect(address()).toBe('/join');
    });

    it('TC-72-07 the navigation bar opens each main screen and marks it', async () => {
      const harness = await RouterTestingHarness.create('/home');
      const links = () => [...harness.fixture.nativeElement.querySelectorAll('nav a')];
      const labels = ['Home', 'Leads', 'Scan', 'Sync', 'Settings'];
      expect(links().map((link) => link.textContent.trim())).toEqual(labels);

      for (const [label, url] of [
        ['Leads', '/leads'],
        ['Sync', '/sync'],
        ['Settings', '/settings'],
        ['Home', '/home'],
      ]) {
        links()[labels.indexOf(label)].click();
        await harness.fixture.whenStable();

        expect(address()).toBe(url);
        const marked = links().filter((link) => link.getAttribute('aria-current') === 'page');
        expect(marked.map((link) => link.textContent.trim())).toEqual([label]);
      }

      links()[labels.indexOf('Scan')].click();
      await harness.fixture.whenStable();
      expect(address()).toBe('/scan');
      expect(links()).toEqual([]);
    });

    it('TC-72-10 does not join twice', async () => {
      await RouterTestingHarness.create('/join');

      expect(address()).toBe('/home');
    });

    for (const [url, expected] of [
      ['/setup', 'Get this phone ready'],
      ['/scan', 'Scan a lead'],
      ['/capture/1/contact', 'Contact found'],
      ['/capture/1/qualify', 'Qualify the lead'],
      ['/capture/1/saved', 'Lead saved'],
      ['/leads', 'My leads'],
      ['/leads/1', 'Lead'],
      ['/sync', 'Sync'],
      ['/settings', 'Settings'],
      ['/check-in', 'Check-in mode'],
    ]) {
      it(`TC-72-11 ${url} is open to a scanner`, async () => {
        const harness = await RouterTestingHarness.create(url);

        expect(address()).toBe(url);
        expect(title(harness)).toBe(expected);
      });
    }
  });

  for (const url of ['/does-not-exist', '/stand']) {
    it(`TC-72-06, TC-72-12 ${url} is not a page`, async () => {
      const harness = await RouterTestingHarness.create(url);

      expect(title(harness)).toBe('Page not found');
      expect(harness.routeNativeElement?.querySelector('a')?.getAttribute('href')).toBe('/home');
    });
  }
});
