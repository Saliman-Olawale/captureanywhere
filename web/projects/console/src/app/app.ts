import { Component } from '@angular/core';
import { Brand } from 'shared';

@Component({
  selector: 'console-root',
  imports: [Brand],
  template: `
    <header><shared-brand /></header>
    <main><h1>Web console</h1></main>
  `,
  styles: `
    :host {
      display: block;
      padding: 1.25rem;
    }
  `,
})
export class App {}
