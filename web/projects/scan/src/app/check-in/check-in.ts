import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-check-in',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Check-in mode</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class CheckIn {}
