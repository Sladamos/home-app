import { bootstrapApplication } from '@angular/platform-browser';
import { HomeAppRoot } from '@home-app/shell';
import { appConfig } from './app/app.config';

bootstrapApplication(HomeAppRoot, appConfig).catch((err) => console.error(err));
