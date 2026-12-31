import { TestBed } from '@angular/core/testing';
import { Home } from './home';

describe('Home', () => {
  const OFFLINE = 'Offline.';

  async function open() {
    const fixture = TestBed.createComponent(Home);
    await fixture.whenStable();
    return {
      text: () => fixture.nativeElement.textContent as string,
      async receives(event: 'online' | 'offline') {
        window.dispatchEvent(new Event(event));
        await fixture.whenStable();
      },
    };
  }

  afterEach(() => vi.restoreAllMocks());

  it('opens without a lead', async () => {
    const home = await open();

    expect(home.text()).toContain('CaptureAnywhere');
    expect(home.text()).toContain('No leads yet');
    expect(home.text()).not.toContain(OFFLINE);
  });

  it('says that the phone is offline when the app starts without a network', async () => {
    vi.spyOn(navigator, 'onLine', 'get').mockReturnValue(false);

    expect((await open()).text()).toContain(OFFLINE);
  });

  it('follows the network while it is open', async () => {
    const home = await open();

    await home.receives('offline');
    expect(home.text()).toContain(OFFLINE);

    await home.receives('online');
    expect(home.text()).not.toContain(OFFLINE);
  });
});
