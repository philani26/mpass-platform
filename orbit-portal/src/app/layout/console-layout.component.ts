import {Component, computed, inject, signal} from '@angular/core';
import {NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet} from '@angular/router';
import {filter} from 'rxjs';

import {ApiService} from '../core/api.service';
import {AuthService} from '../core/auth.service';

interface NavItem {
  path: string;
  label: string;
  icon: string;
  admin?: boolean;
}

/** Console frame: dark sidebar (role-aware), top bar with the user menu, routed page. */
@Component({
  selector: 'app-console-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="console">
      <aside class="console-sidebar" [class.open]="menuOpen()" aria-label="Console navigation">
        <a class="app-brand fs-5 px-2 mb-2" routerLink="/dashboard"><span class="mark"><i class="bi bi-globe2" aria-hidden="true"></i></span>Orbit</a>
        @for (section of sections(); track section.title) {
          <div class="nav-section">{{ section.title }}</div>
          <nav class="nav flex-column gap-1">
            @for (item of section.items; track item.path) {
              <a class="nav-link" [routerLink]="item.path" routerLinkActive="active" ariaCurrentWhenActive="page"><i class="bi {{ item.icon }}" aria-hidden="true"></i>{{ item.label }}</a>
            }
          </nav>
        }
        <div class="sidebar-card mt-4">
          <div class="text-white fw-semibold">{{ auth.isAdmin() ? 'Administrator' : 'Developer' }}</div>
          <div class="text-secondary">{{ auth.user()?.companyName || (auth.isAdmin() ? 'All companies' : 'No company linked yet') }}</div>
        </div>
      </aside>
      <div class="sidebar-backdrop" [class.show]="menuOpen()" (click)="menuOpen.set(false)" aria-hidden="true"></div>

      <div class="console-main">
        <header class="console-topbar">
          <div class="d-flex align-items-center gap-2 px-3 px-lg-4 py-2">
            <button class="btn btn-light d-lg-none" type="button" aria-label="Open menu" [attr.aria-expanded]="menuOpen()" (click)="menuOpen.set(!menuOpen())"><i class="bi bi-list fs-5"></i></button>
            <a class="btn btn-link text-secondary d-none d-md-inline-flex align-items-center" routerLink="/"><i class="bi bi-box-arrow-up-right me-2" aria-hidden="true"></i>View website</a>
            <div class="ms-auto dropdown">
              <button class="btn btn-light d-flex align-items-center gap-2 border-0 bg-transparent" type="button" data-bs-toggle="dropdown" aria-expanded="false" aria-label="Account menu">
                @if (picture()) { <img class="avatar round" [src]="picture()" alt=""> } @else { <span class="avatar round text-bg-primary">{{ initials() }}</span> }
                <span class="d-none d-sm-flex flex-column text-start lh-sm">
                  <span class="fw-semibold">{{ auth.user()?.firstName }} {{ auth.user()?.lastName }}</span>
                  <small class="text-secondary">{{ auth.isAdmin() ? 'Administrator' : 'Developer' }}</small>
                </span>
                <i class="bi bi-chevron-down small text-secondary" aria-hidden="true"></i>
              </button>
              <ul class="dropdown-menu dropdown-menu-end shadow border-0 p-2">
                <li><span class="dropdown-item-text small text-secondary">{{ auth.user()?.email }}</span></li>
                <li><hr class="dropdown-divider"></li>
                <li><a class="dropdown-item rounded" routerLink="/profile"><i class="bi bi-person me-2"></i>Profile</a></li>
                <li><button class="dropdown-item rounded text-danger" type="button" (click)="auth.logout()"><i class="bi bi-box-arrow-right me-2"></i>Sign out</button></li>
              </ul>
            </div>
          </div>
        </header>
        <main class="console-content"><router-outlet></router-outlet></main>
      </div>
    </div>`,
})
export class ConsoleLayoutComponent {
  auth = inject(AuthService);
  menuOpen = signal(false);

  private nav: {title: string; items: NavItem[]}[] = [
    {title: 'Overview', items: [{path: '/dashboard', label: 'Dashboard', icon: 'bi-speedometer2'}]},
    {title: 'Mini apps', items: [
      {path: '/mini-apps', label: 'Mini apps', icon: 'bi-grid-3x3-gap'},
      {path: '/events', label: 'Analytics', icon: 'bi-graph-up'},
      {path: '/usage-report', label: 'Usage report', icon: 'bi-bar-chart'},
    ]},
    {title: 'Engagement', items: [
      {path: '/messages', label: 'Messages', icon: 'bi-send', admin: true},
      {path: '/templates', label: 'Templates', icon: 'bi-file-earmark-text', admin: true},
      {path: '/holidays', label: 'Holidays', icon: 'bi-calendar-event'},
      {path: '/social-media-platforms', label: 'Social platforms', icon: 'bi-share', admin: true},
      {path: '/posts', label: 'Social posts', icon: 'bi-megaphone', admin: true},
    ]},
    {title: 'Administration', items: [
      {path: '/companies', label: 'Companies', icon: 'bi-building'},
      {path: '/users', label: 'Users', icon: 'bi-people', admin: true},
      {path: '/enquiries', label: 'Enquiries', icon: 'bi-envelope', admin: true},
    ]},
  ];

  sections = computed(() => this.nav
    .map(s => ({...s, items: s.items.filter(i => !i.admin || this.auth.isAdmin())}))
    .filter(s => s.items.length));

  picture = computed(() => ApiService.fileUrl(this.auth.user()?.profilePicture));
  initials = computed(() => {
    const u = this.auth.user();
    return u ? (u.firstName[0] + u.lastName[0]).toUpperCase() : '';
  });

  constructor() {
    inject(Router).events.pipe(filter(e => e instanceof NavigationEnd)).subscribe(() => this.menuOpen.set(false));
  }
}
