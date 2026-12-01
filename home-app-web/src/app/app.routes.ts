import { Routes } from '@angular/router';
import { WelcomePage } from './shell/welcome-page';

export const routes: Routes = [
  { path: '', component: WelcomePage },
  { path: '**', redirectTo: '' },
];
