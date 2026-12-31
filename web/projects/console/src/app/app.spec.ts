import { TestBed } from '@angular/core/testing';
import { App } from './app';

describe('Web console', () => {
  it('opens', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('CaptureAnywhere');
    expect(fixture.nativeElement.querySelector('h1').textContent).toBe('Web console');
  });
});
