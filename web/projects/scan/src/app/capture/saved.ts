import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-saved',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Lead saved</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class Saved {}
