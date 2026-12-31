import { TestBed } from '@angular/core/testing';
import { Brand } from './brand';

describe('Brand', () => {
  it('shows the name of the product', async () => {
    const fixture = TestBed.createComponent(Brand);
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent.trim()).toBe('CaptureAnywhere');
  });
});
