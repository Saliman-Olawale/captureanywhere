import { Routes } from '@angular/router';
import { withoutSession, withSession } from './session';

/** Each screen is downloaded when it opens. The service worker keeps them all, so they also open offline. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'home' },
  {
    path: 'join',
    title: 'Join the event',
    canActivate: [withoutSession],
    loadComponent: () => import('./join/join').then((m) => m.Join),
  },
  {
    path: '',
    canActivateChild: [withSession],
    children: [
      {
        path: 'setup',
        title: 'Get this phone ready',
        loadComponent: () => import('./setup/setup').then((m) => m.Setup),
      },
      {
        path: 'home',
        title: 'Home',
        loadComponent: () => import('./home/home').then((m) => m.Home),
      },
      {
        path: 'scan',
        title: 'Scan a lead',
        loadComponent: () => import('./scan/scan').then((m) => m.Scan),
      },
      {
        path: 'capture/:id/contact',
        title: 'Contact found',
        loadComponent: () => import('./capture/contact').then((m) => m.Contact),
      },
      {
        path: 'capture/:id/qualify',
        title: 'Qualify the lead',
        loadComponent: () => import('./capture/qualify').then((m) => m.Qualify),
      },
      {
        path: 'capture/:id/saved',
        title: 'Lead saved',
        loadComponent: () => import('./capture/saved').then((m) => m.Saved),
      },
      {
        path: 'leads',
        title: 'My leads',
        loadComponent: () => import('./leads/leads').then((m) => m.Leads),
      },
      {
        path: 'leads/:id',
        title: 'Lead',
        loadComponent: () => import('./leads/lead-detail').then((m) => m.LeadDetail),
      },
      {
        path: 'sync',
        title: 'Sync',
        loadComponent: () => import('./sync/sync').then((m) => m.Sync),
      },
      {
        path: 'settings',
        title: 'Settings',
        loadComponent: () => import('./settings/settings').then((m) => m.Settings),
      },
      {
        path: 'check-in',
        title: 'Check-in mode',
        loadComponent: () => import('./check-in/check-in').then((m) => m.CheckIn),
      },
    ],
  },
  {
    path: '**',
    title: 'Page not found',
    loadComponent: () => import('./not-found/not-found').then((m) => m.NotFound),
  },
];
