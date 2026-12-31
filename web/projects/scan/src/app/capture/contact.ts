import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-contact',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Contact found</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class Contact {}
