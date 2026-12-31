import { Component } from '@angular/core';

/** The name of the product, at the top of both applications. */
@Component({
  selector: 'shared-brand',
  template: `
    <img src="favicon.svg" alt="" width="28" height="28" />
    CaptureAnywhere
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      font-weight: 700;
    }
  `,
})
export class Brand {}
