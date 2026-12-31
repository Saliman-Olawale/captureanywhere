import { Injectable, signal } from '@angular/core';

/** Follows the network of the phone. "Online" does not promise that the hub answers. */
@Injectable({ providedIn: 'root' })
export class Network {
  private readonly state = signal(navigator.onLine);
  readonly online = this.state.asReadonly();

  constructor() {
    window.addEventListener('online', () => this.state.set(true));
    window.addEventListener('offline', () => this.state.set(false));
  }
}
