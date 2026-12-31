import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-scanner',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Scan a lead</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class Scan {}
