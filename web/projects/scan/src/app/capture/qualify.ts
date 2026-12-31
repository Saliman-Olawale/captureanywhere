import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'scan-qualify',
  imports: [RouterLink],
  template: `
    <main>
      <h1>Qualify the lead</h1>
      <a routerLink="/home">Home</a>
    </main>
  `,
})
export class Qualify {}
