import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Session } from '../session';

@Component({
  selector: 'scan-join',
  template: `
    <main>
      <h1>Join the event</h1>
      <!-- Temporary, until the invitation link (CA-79). -->
      <button type="button" (click)="startTestSession()">Start a test session</button>
    </main>
  `,
})
export class Join {
  private readonly session = inject(Session);
  private readonly router = inject(Router);

  protected startTestSession(): void {
    this.session.start();
    this.router.navigateByUrl('/setup');
  }
}
