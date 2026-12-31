import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-not-found',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Page not found</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class NotFound {}
