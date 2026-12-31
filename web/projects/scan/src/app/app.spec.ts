import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';

describe('Scan app', () => {
  async function open(url: string) {
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
    const harness = await RouterTestingHarness.create(url);
    return harness.routeNativeElement?.querySelector('h1')?.textContent;
  }

  it('TC-72-06 says that an unknown page does not exist', async () => {
    expect(await open('/does-not-exist')).toBe('Page not found');
  });

  it('TC-72-12 does not know the stands, which are in V2', async () => {
    expect(await open('/stand')).toBe('Page not found');
  });
});
