import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

/** The navigation bar, under the four main screens. The other screens use the whole height. */
@Component({
  selector: 'scan-shell',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './shell.html',
  styleUrl: './shell.css',
})
export class Shell {
  /** The icon is the path of an SVG drawing of 24 × 24. */
  protected readonly items = [
    {
      path: '/home',
      label: 'Home',
      icon: 'M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z',
    },
    {
      path: '/leads',
      label: 'Leads',
      icon: 'M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01',
    },
    {
      path: '/scan',
      label: 'Scan',
      icon: 'M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M7 12h10',
    },
    {
      path: '/sync',
      label: 'Sync',
      icon: 'M21 12a9 9 0 0 1-15.5 6.2L3 16M3 12a9 9 0 0 1 15.5-6.2L21 8M21 3v5h-5M3 21v-5h5',
    },
    {
      path: '/settings',
      label: 'Settings',
      icon: 'M4 6h10M18 6h2M14 6a2 2 0 1 0 4 0a2 2 0 1 0-4 0M4 12h4M12 12h8M8 12a2 2 0 1 0 4 0a2 2 0 1 0-4 0M4 18h12M16 18a2 2 0 1 0 4 0a2 2 0 1 0-4 0',
    },
  ];
}
