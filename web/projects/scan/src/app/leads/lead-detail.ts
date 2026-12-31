import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-lead-detail',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Lead</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class LeadDetail {}
