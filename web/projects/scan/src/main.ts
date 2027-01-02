import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { approveServiceWorker } from './app/service-worker-file';

approveServiceWorker(window);
bootstrapApplication(App, appConfig).catch((err) => console.error(err));
