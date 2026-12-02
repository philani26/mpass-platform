import {Routes} from '@angular/router';

import {RESOURCES} from './console/resources';
import {adminGuard, authGuard, guestGuard} from './core/guards';
import {ConsoleLayoutComponent} from './layout/console-layout.component';
import {PublicLayoutComponent} from './layout/public-layout.component';

const publicPages = () => import('./public/public-pages');
const authPages = () => import('./auth/auth-pages');
const consolePages = () => import('./console/console-pages');
const miniAppPages = () => import('./console/mini-app-pages');
const resourcePages = () => import('./console/resource-pages');

/** A generic list + detail route pair for one console module. */
function crud(list: string, detail: string, key: string, admin = false): Routes {
  const guard = admin ? [adminGuard] : [];
  return [
    {path: list, canActivate: guard, data: {config: RESOURCES[key]}, title: `${RESOURCES[key].title} · Orbit`,
      loadComponent: () => resourcePages().then(m => m.ResourceListPage)},
    {path: `${detail}/:id`, canActivate: guard, data: {config: RESOURCES[key]}, title: `${RESOURCES[key].title} · Orbit`,
      loadComponent: () => resourcePages().then(m => m.ResourceFormPage)},
  ];
}

/** Paths follow the original mPaaS site, mpaas.seedinc.co.za (register, login, reset-login, update-password/:otp, mini-apps, mini-app/:id, …). */
export const routes: Routes = [
  {
    path: '', component: PublicLayoutComponent, children: [
      {path: '', title: 'Orbit — One app. Endless mini apps.', loadComponent: () => publicPages().then(m => m.HomePage)},
      {path: 'what-is-orbit', title: 'What is Orbit', loadComponent: () => publicPages().then(m => m.WhatIsPage)},
      {path: 'how-it-works', title: 'How it works · Orbit', loadComponent: () => publicPages().then(m => m.HowItWorksPage)},
      {path: 'benefits', title: 'Benefits · Orbit', loadComponent: () => publicPages().then(m => m.BenefitsPage)},
      {path: 'developer-docs', title: 'Developer docs · Orbit', loadComponent: () => publicPages().then(m => m.DeveloperDocsPage)},
      {path: 'contact', title: 'Contact · Orbit', loadComponent: () => publicPages().then(m => m.ContactPage)},
      {path: 'terms-of-use', title: 'Terms of use · Orbit', loadComponent: () => publicPages().then(m => m.TermsPage)},
      {path: 'privacy-policy', title: 'Privacy policy · Orbit', loadComponent: () => publicPages().then(m => m.PrivacyPage)},
    ],
  },

  {path: 'login', canActivate: [guestGuard], title: 'Sign in · Orbit', loadComponent: () => authPages().then(m => m.LoginPage)},
  {path: 'register', canActivate: [guestGuard], title: 'Register · Orbit', loadComponent: () => authPages().then(m => m.RegisterPage)},
  {path: 'reset-login', title: 'Forgot username · Orbit', loadComponent: () => authPages().then(m => m.ResetLoginPage)},
  {path: 'update-password/:otp', title: 'Set a new password · Orbit', loadComponent: () => authPages().then(m => m.UpdatePasswordPage)},

  {
    path: '', component: ConsoleLayoutComponent, canActivate: [authGuard], children: [
      {path: 'dashboard', title: 'Dashboard · Orbit', loadComponent: () => consolePages().then(m => m.DashboardPage)},
      {path: 'profile', title: 'Profile · Orbit', loadComponent: () => consolePages().then(m => m.ProfilePage)},

      {path: 'mini-apps', data: {config: RESOURCES['miniApps']}, title: 'Mini apps · Orbit', loadComponent: () => resourcePages().then(m => m.ResourceListPage)},
      {path: 'mini-app/:id', title: 'Mini app · Orbit', loadComponent: () => miniAppPages().then(m => m.MiniAppPage)},
      {path: 'versions/:id', redirectTo: 'mini-app/:id'},
      {path: 'version/:id', title: 'Version · Orbit', loadComponent: () => miniAppPages().then(m => m.VersionPage)},
      {path: 'events', title: 'Analytics · Orbit', loadComponent: () => consolePages().then(m => m.AnalyticsPage)},
      {path: 'usage-report', title: 'Usage report · Orbit', loadComponent: () => consolePages().then(m => m.UsageReportPage)},

      ...crud('companies', 'company', 'companies'),
      ...crud('users', 'user', 'users', true),
      ...crud('templates', 'template', 'templates', true),
      ...crud('messages', 'message', 'messages', true),
      ...crud('holidays', 'holiday', 'holidays'),
      ...crud('social-media-platforms', 'social-media-platform', 'socialMediaPlatforms', true),
      ...crud('posts', 'post', 'socialMediaPosts', true),
      {path: 'enquiries', canActivate: [adminGuard], title: 'Enquiries · Orbit', loadComponent: () => consolePages().then(m => m.EnquiriesPage)},
    ],
  },

  {path: '**', redirectTo: ''},
];
