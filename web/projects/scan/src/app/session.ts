import { inject, Injectable, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

const STORAGE_KEY = 'test-session';

/**
 * Says whether this phone has joined an event. It reads the phone only, so the app also opens offline.
 * Temporary: a test session, until the real tokens (CA-19).
 */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly state = signal(localStorage.getItem(STORAGE_KEY) !== null);
  readonly valid = this.state.asReadonly();

  start(): void {
    localStorage.setItem(STORAGE_KEY, 'started');
    this.state.set(true);
  }

  /** The scanner leaves the event, or the administrator revokes the phone. */
  end(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.state.set(false);
  }
}

export const withSession: CanActivateFn = () =>
  inject(Session).valid() || inject(Router).parseUrl('/join');

export const withoutSession: CanActivateFn = () =>
  !inject(Session).valid() || inject(Router).parseUrl('/home');
