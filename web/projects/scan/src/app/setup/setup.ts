import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-setup',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Get this phone ready</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class Setup {}
