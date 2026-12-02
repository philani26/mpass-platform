import {DatePipe, DecimalPipe, PercentPipe} from '@angular/common';
import {Component, OnInit, computed, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';

import {ApiService} from '../core/api.service';
import {AuthService} from '../core/auth.service';
import {AnalyticsEvent, Cohort, Dashboard, FunnelStep, LoginResponse, MiniApp, Page, UsageReport, User} from '../core/models';
import {fieldErrors} from '../core/http.interceptor';
import {ToastService} from '../core/toast.service';
import {ResourceConfig} from '../shared/resource';
import {ResourceFormComponent} from '../shared/resource-form.component';
import {StatusBadgeComponent} from '../shared/status-badge.component';
import {RESOURCES} from './resources';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, FormsModule, DatePipe, DecimalPipe, StatusBadgeComponent],
  template: `
    <section class="welcome-banner mb-4">
      <div class="row align-items-center g-3">
        <div class="col-lg-8">
          <span class="d-inline-flex align-items-center gap-2 small text-muted-light"><span class="pulse-dot"></span>All systems running</span>
          <h1 class="h3 fw-bold text-white mt-2 mb-1">Welcome back, {{ auth.user()?.firstName }}</h1>
          <p class="text-muted-light mb-0">{{ auth.isAdmin() ? 'Here is how your super app ecosystem is doing today.' : 'Build, publish and track your company\\'s mini apps.' }}</p>
        </div>
        <div class="col-lg-4 d-flex flex-wrap gap-2 justify-content-lg-end">
          <a class="btn btn-light" routerLink="/mini-app/new"><i class="bi bi-plus-lg me-1"></i>New mini app</a>
          <a class="btn btn-outline-light" routerLink="/usage-report"><i class="bi bi-bar-chart me-1"></i>Usage</a>
        </div>
      </div>
    </section>

    @if (!auth.isAdmin() && !auth.user()?.companyId) {
      <div class="card mb-4">
        <div class="card-body p-4">
          <div class="d-flex gap-3 align-items-start">
            <span class="icon-tile warning"><i class="bi bi-building-add" aria-hidden="true"></i></span>
            <div class="flex-grow-1">
              <h2 class="h5 fw-bold mb-1">Set up your company</h2>
              <p class="text-secondary mb-3">Mini apps belong to a company. Create yours to start building — you will be linked to it straight away.
                If your company is already on Orbit, ask its administrator to add you instead.</p>
              <form class="row g-2 align-items-start" (ngSubmit)="createCompany()" novalidate>
                <div class="col-md-5">
                  <label class="visually-hidden" for="companyName">Company name</label>
                  <input class="form-control" id="companyName" name="companyName" placeholder="Company name *" [class.is-invalid]="companyError()"
                         [(ngModel)]="companyName" autocomplete="organization">
                  @if (companyError()) { <div class="invalid-feedback">{{ companyError() }}</div> }
                </div>
                <div class="col-md-4">
                  <label class="visually-hidden" for="registration">Registration number</label>
                  <input class="form-control" id="registration" name="registration" placeholder="Registration number (optional)" [(ngModel)]="registration">
                </div>
                <div class="col-md-3 d-grid">
                  <button class="btn btn-primary" type="submit" [disabled]="creating()">
                    @if (creating()) { <span class="spinner-border spinner-border-sm me-1"></span> } Create company
                  </button>
                </div>
              </form>
            </div>
          </div>
        </div>
      </div>
    }

    @if (data(); as d) {
      <div class="row g-3">
        @for (s of stats(); track s.label) {
          <div class="col-sm-6 col-xl-3">
            <a class="card card-stat card-lift h-100 text-body" [routerLink]="s.link">
              <div class="d-flex justify-content-between align-items-start">
                <div><div class="label">{{ s.label }}</div><div class="value mt-2">{{ s.value | number }}</div></div>
                <span class="icon-tile {{ s.tone }}"><i class="bi {{ s.icon }}" aria-hidden="true"></i></span>
              </div>
            </a>
          </div>
        }
      </div>

      <div class="card mt-4">
        <div class="card-header d-flex justify-content-between align-items-center">
          <div><h2 class="h6 fw-bold mb-0">Latest versions</h2><small class="text-secondary">Recently created or published releases</small></div>
          <a routerLink="/mini-apps" class="btn btn-sm btn-outline-secondary">All mini apps</a>
        </div>
        <div class="list-group list-group-flush">
          @for (v of d.latestVersions; track v.id) {
            <a class="list-group-item list-group-item-action d-flex justify-content-between align-items-center gap-3 py-3" [routerLink]="['/version', v.id]">
              <span class="d-flex align-items-center gap-3 min-w-0">
                <span class="icon-tile"><i class="bi bi-box-seam" aria-hidden="true"></i></span>
                <span class="text-truncate"><b>{{ v.miniAppName }}</b> <span class="text-secondary">v{{ v.versionNumber }}</span><br><small class="text-secondary">{{ v.displayTitle }}</small></span>
              </span>
              <span class="d-flex gap-3 align-items-center flex-none"><app-status-badge [value]="v.status"></app-status-badge><small class="text-secondary d-none d-md-inline">{{ v.createdAt | date:'mediumDate' }}</small></span>
            </a>
          } @empty {
            <div class="empty-state">
              <span class="icon-tile"><i class="bi bi-rocket-takeoff" aria-hidden="true"></i></span>
              <h3>No versions yet</h3>
              <p class="mb-3">Create a mini app, then publish its first version.</p>
              <a class="btn btn-primary btn-sm" routerLink="/mini-app/new"><i class="bi bi-plus-lg me-1"></i>Create a mini app</a>
            </div>
          }
        </div>
      </div>
    } @else {
      <div class="row g-3">@for (i of [1, 2, 3, 4]; track i) { <div class="col-sm-6 col-xl-3"><div class="card card-stat placeholder-glow"><span class="placeholder col-6"></span><span class="placeholder col-4 mt-3" style="height:1.8rem"></span></div></div> }</div>
    }`,
})
export class DashboardPage implements OnInit {
  auth = inject(AuthService);
  private api = inject(ApiService);
  private toasts = inject(ToastService);
  data = signal<Dashboard | null>(null);
  companyName = '';
  registration = '';
  companyError = signal('');
  creating = signal(false);

  stats = computed(() => {
    const d = this.data();
    if (!d) {
      return [];
    }
    const all = [
      {label: 'Mini apps', value: d.miniApps, icon: 'bi-grid-3x3-gap', tone: '', link: '/mini-apps'},
      {label: 'Published versions', value: d.publishedVersions, icon: 'bi-rocket-takeoff', tone: 'success', link: '/mini-apps'},
      {label: 'Downloads', value: d.downloads, icon: 'bi-download', tone: 'info', link: '/usage-report', admin: true},
      {label: 'Opens', value: d.opens, icon: 'bi-play-circle', tone: 'violet', link: '/usage-report', admin: true},
      {label: 'Companies', value: d.companies, icon: 'bi-building', tone: '', link: '/companies', admin: true},
      {label: 'Users', value: d.users, icon: 'bi-people', tone: 'info', link: '/users', admin: true},
      {label: 'Open enquiries', value: d.openEnquiries, icon: 'bi-envelope', tone: 'warning', link: '/enquiries', admin: true},
    ];
    return all.filter(s => !s.admin || this.auth.isAdmin());
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.get<Dashboard>('dashboard').subscribe(d => this.data.set(d));
  }

  /** Self-service onboarding: create the developer's company and switch to the re-issued token. */
  createCompany(): void {
    if (!this.companyName.trim()) {
      this.companyError.set('Company name is required');
      return;
    }
    this.companyError.set('');
    this.creating.set(true);
    this.api.post<LoginResponse>('users/profile/company', {name: this.companyName.trim(), registration: this.registration.trim()}).subscribe({
      next: r => {
        this.auth.useLogin(r);
        this.creating.set(false);
        this.toasts.success(`${r.user.companyName} is ready`, 'You can now create mini apps.');
        this.load();
      },
      error: e => {
        this.creating.set(false);
        this.companyError.set(fieldErrors(e)['name'] || '');
      },
    });
  }
}

/** The signed-in user's own profile (/profile). */
@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ResourceFormComponent],
  template: `<div style="max-width: 860px"><app-resource-form [config]="config" singletonPath="users/profile" heading="Profile" (saved)="saved($event)"></app-resource-form></div>`,
})
export class ProfilePage {
  private auth = inject(AuthService);
  config: ResourceConfig = {
    ...RESOURCES['users'], writers: 'all',
    fields: [
      {key: 'profilePicture', label: 'Profile picture', type: 'image', col: 12},
      {key: 'firstName', label: 'First name', type: 'text', required: true},
      {key: 'lastName', label: 'Surname', type: 'text', required: true},
      {key: 'email', label: 'Email (username)', type: 'email', required: true},
      {key: 'contactNumber', label: 'Contact number', type: 'tel', required: true},
      {key: 'password', label: 'New password', type: 'password', hint: 'Leave blank to keep your current password.'},
    ],
  };

  saved(user: Record<string, unknown>): void {
    this.auth.updateUser(user as unknown as User);
  }
}

interface Enquiry {
  id: number;
  name: string;
  email: string;
  organisation: string | null;
  message: string;
  handled: boolean;
  createdAt: string;
}

/** Contact-form enquiries (administrators). */
@Component({
  selector: 'app-enquiries',
  standalone: true,
  imports: [DatePipe],
  template: `
    <h1 class="page-title h3">Enquiries</h1>
    <p class="page-sub mb-4">Messages sent from the public Contact page.</p>
    @for (e of enquiries(); track e.id) {
      <div class="card card-body mb-3" [class.opacity-75]="e.handled">
        <div class="d-flex flex-wrap justify-content-between gap-2">
          <div><b>{{ e.name }}</b> · <a [href]="'mailto:' + e.email">{{ e.email }}</a>@if (e.organisation) { · {{ e.organisation }} }</div>
          <small class="text-secondary">{{ e.createdAt | date:'medium' }}</small>
        </div>
        <p class="mt-2 mb-2" style="white-space: pre-line">{{ e.message }}</p>
        <div>
          @if (e.handled) { <span class="badge text-bg-success">Handled</span> }
          @else { <button class="btn btn-sm btn-outline-success" (click)="handled(e)"><i class="bi bi-check2 me-1"></i>Mark handled</button> }
        </div>
      </div>
    } @empty {
      <div class="card card-body text-center text-secondary py-5">No enquiries yet.</div>
    }`,
})
export class EnquiriesPage implements OnInit {
  private api = inject(ApiService);
  enquiries = signal<Enquiry[]>([]);

  ngOnInit(): void {
    this.api.get<Page<Enquiry>>('contact', {size: 100}).subscribe(p => this.enquiries.set(p.content));
  }

  handled(e: Enquiry): void {
    this.api.post<Enquiry>(`contact/${e.id}/handled`).subscribe(u => this.enquiries.update(list => list.map(x => x.id === u.id ? u : x)));
  }
}

const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];

/** Monthly downloads / opens per mini app (/usage-report). */
@Component({
  selector: 'app-usage-report',
  standalone: true,
  imports: [FormsModule, DecimalPipe, DatePipe],
  template: `
    <div class="d-flex flex-wrap align-items-end justify-content-between gap-3 mb-4">
      <div><h1 class="page-title h3">Usage report</h1><p class="page-sub">Downloads and opens of mini app versions.</p></div>
      <div class="d-flex gap-2">
        <select class="form-select" aria-label="Month" [(ngModel)]="month" (ngModelChange)="load()">
          @for (m of months; track m; let i = $index) { <option [ngValue]="i + 1">{{ m }}</option> }
        </select>
        <select class="form-select" aria-label="Year" [(ngModel)]="year" (ngModelChange)="load()">
          @for (y of years; track y) { <option [ngValue]="y">{{ y }}</option> }
        </select>
      </div>
    </div>
    @if (report(); as r) {
      <div class="row g-3 mb-4">
        @for (s of [{l: 'Downloads', v: r.downloads, i: 'bi-download'}, {l: 'Opens', v: r.opens, i: 'bi-play-circle'}, {l: 'Unique installs', v: r.uniqueInstalls, i: 'bi-phone'}]; track s.l) {
          <div class="col-md-4"><div class="card card-body card-stat"><div class="d-flex justify-content-between"><div><div class="value">{{ s.v | number }}</div><div class="label mt-2">{{ s.l }}</div></div><span class="icon-tile"><i class="bi {{ s.i }}"></i></span></div></div></div>
        }
      </div>
      <div class="card mb-4">
        <div class="card-header bg-white"><h2 class="h6 fw-bold mb-0">Per day</h2></div>
        <div class="card-body">
          <div class="d-flex align-items-end gap-1" style="height: 160px" role="img" [attr.aria-label]="'Daily opens and downloads for ' + months[r.month - 1]">
            @for (d of r.days; track d.date) {
              <div class="flex-fill d-flex flex-column justify-content-end" style="height: 100%" [title]="(d.date | date:'d MMM') + ': ' + d.opens + ' opens, ' + d.downloads + ' downloads'">
                <div class="bg-primary rounded-top" [style.height.%]="pct(d.opens)"></div>
                <div class="bg-success" [style.height.%]="pct(d.downloads)" style="opacity:.6"></div>
              </div>
            }
          </div>
          <div class="small text-secondary mt-2"><span class="badge text-bg-primary">&nbsp;</span> Opens &nbsp; <span class="badge text-bg-success opacity-75">&nbsp;</span> Downloads</div>
        </div>
      </div>
      <div class="card">
        <div class="table-responsive">
          <table class="table align-middle mb-0">
            <thead><tr><th>Mini app</th><th class="text-end">Downloads</th><th class="text-end">Opens</th><th class="text-end">Unique installs</th></tr></thead>
            <tbody>
              @for (a of r.apps; track a.miniAppId) {
                <tr><td>{{ a.miniApp }}</td><td class="text-end">{{ a.downloads | number }}</td><td class="text-end">{{ a.opens | number }}</td><td class="text-end">{{ a.uniqueInstalls | number }}</td></tr>
              } @empty {
                <tr><td colspan="4" class="text-center text-secondary py-4">No usage in {{ months[r.month - 1] }} {{ r.year }}.</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    }`,
})
export class UsageReportPage implements OnInit {
  private api = inject(ApiService);
  months = MONTHS;
  year = new Date().getFullYear();
  month = new Date().getMonth() + 1;
  years = [0, 1, 2, 3].map(n => this.year - n);
  report = signal<UsageReport | null>(null);
  private max = 1;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.get<UsageReport>('version-usage/report', {year: this.year, month: this.month}).subscribe(r => {
      this.max = Math.max(1, ...r.days.map(d => d.opens + d.downloads));
      this.report.set(r);
    });
  }

  pct(n: number): number {
    return (n / this.max) * 100;
  }
}

/** Analytics (/events): event explorer, funnel and retention for one mini app. */
@Component({
  selector: 'app-analytics',
  standalone: true,
  imports: [FormsModule, DatePipe, PercentPipe, DecimalPipe],
  template: `
    <div class="d-flex flex-wrap align-items-end justify-content-between gap-3 mb-4">
      <div><h1 class="page-title h3">Analytics</h1><p class="page-sub">Custom events reported by mini apps.</p></div>
      <select class="form-select w-auto" aria-label="Mini app" [(ngModel)]="appId" (ngModelChange)="selectApp()">
        @for (a of apps(); track a.id) { <option [ngValue]="a.id">{{ a.name }}</option> }
      </select>
    </div>

    @if (!apps().length) {
      <div class="card card-body text-center text-secondary py-5">Create a mini app and send events with its API key to see analytics.</div>
    } @else {
      <ul class="nav nav-tabs mb-3">
        @for (t of tabs; track t) { <li class="nav-item"><button class="nav-link" [class.active]="tab() === t" (click)="tab.set(t)">{{ t }}</button></li> }
      </ul>

      @switch (tab()) {
        @case ('Explorer') {
          <div class="card">
            <div class="card-body border-bottom d-flex flex-wrap gap-2">
              <select class="form-select w-auto" aria-label="Event name" [(ngModel)]="name" (ngModelChange)="explore(0)">
                <option value="">All events</option>
                @for (n of names(); track n) { <option [value]="n">{{ n }}</option> }
              </select>
              <input class="form-control w-auto" placeholder="Install id" aria-label="Install id" [(ngModel)]="installId" (keyup.enter)="explore(0)">
              <select class="form-select w-auto" aria-label="Per page" [(ngModel)]="perPage" (ngModelChange)="explore(0)">
                @for (n of [25, 50, 100]; track n) { <option [ngValue]="n">{{ n }} per page</option> }
              </select>
            </div>
            <div class="table-responsive">
              <table class="table table-sm align-middle mb-0">
                <thead><tr><th>When</th><th>Event</th><th>Install</th><th>Session</th><th>Screen</th><th>Properties</th></tr></thead>
                <tbody>
                  @for (e of events()?.content || []; track e.id) {
                    <tr><td class="text-nowrap">{{ e.occurredAt | date:'medium' }}</td><td><code>{{ e.name }}</code></td><td>{{ e.installId }}</td>
                      <td>{{ e.sessionId || '—' }}</td><td>{{ e.screen || '—' }}</td><td><small class="text-secondary">{{ e.properties || '' }}</small></td></tr>
                  } @empty { <tr><td colspan="6" class="text-center text-secondary py-4">No events.</td></tr> }
                </tbody>
              </table>
            </div>
            @if (events(); as p) {
              @if (p.totalPages > 1) {
                <div class="card-footer bg-white d-flex justify-content-between align-items-center">
                  <small class="text-secondary">{{ p.totalElements | number }} events · page {{ p.page + 1 }} of {{ p.totalPages }}</small>
                  <div class="btn-group">
                    <button class="btn btn-outline-secondary btn-sm" [disabled]="p.page === 0" (click)="explore(p.page - 1)"><i class="bi bi-chevron-left"></i></button>
                    <button class="btn btn-outline-secondary btn-sm" [disabled]="p.page + 1 >= p.totalPages" (click)="explore(p.page + 1)"><i class="bi bi-chevron-right"></i></button>
                  </div>
                </div>
              }
            }
          </div>
        }
        @case ('Funnel') {
          <div class="card card-body">
            <div class="row g-2 align-items-end">
              <div class="col-md-6">
                <label class="form-label">Steps, in order</label>
                <div class="d-flex flex-wrap gap-2">
                  @for (s of steps; track $index) {
                    <select class="form-select w-auto" [attr.aria-label]="'Step ' + ($index + 1)" [(ngModel)]="steps[$index]">
                      @for (n of names(); track n) { <option [value]="n">{{ n }}</option> }
                    </select>
                  }
                  <button class="btn btn-outline-secondary" type="button" (click)="steps.push(names()[0] || '')" [disabled]="steps.length >= 6"><i class="bi bi-plus"></i></button>
                  <button class="btn btn-outline-secondary" type="button" (click)="steps.pop()" [disabled]="steps.length <= 2"><i class="bi bi-dash"></i></button>
                </div>
              </div>
              <div class="col-md-3">
                <div class="form-check form-switch"><input class="form-check-input" type="checkbox" id="withinSession" [(ngModel)]="withinSession"><label class="form-check-label" for="withinSession">Within one session</label></div>
              </div>
              <div class="col-md-3 text-md-end"><button class="btn btn-primary" (click)="runFunnel()" [disabled]="steps.length < 2">Run funnel</button></div>
            </div>
            @if (funnel(); as f) {
              <div class="mt-4">
                @for (s of f; track $index) {
                  <div class="mb-3">
                    <div class="d-flex justify-content-between small"><code>{{ s.name }}</code><span>{{ s.installs | number }} installs · {{ s.conversion | percent:'1.0-1' }}</span></div>
                    <div class="progress" role="progressbar" [attr.aria-valuenow]="s.conversion * 100"><div class="progress-bar" [style.width.%]="s.conversion * 100"></div></div>
                  </div>
                }
              </div>
            }
          </div>
        }
        @case ('Retention') {
          <div class="card">
            <div class="card-body border-bottom d-flex flex-wrap gap-2 align-items-center">
              <select class="form-select w-auto" aria-label="Screen" [(ngModel)]="screen" (ngModelChange)="runRetention()">
                <option value="">All screens</option>
                @for (s of screens(); track s) { <option [value]="s">{{ s }}</option> }
              </select>
              <small class="text-secondary">Weekly cohorts by first event; cells show the share still active in later weeks.</small>
            </div>
            <div class="table-responsive">
              <table class="table table-sm text-center align-middle mb-0">
                <thead><tr><th class="text-start">Week of</th><th>Installs</th>@for (w of weekCols; track w) { <th>W{{ w }}</th> }</tr></thead>
                <tbody>
                  @for (c of cohorts(); track c.weekStart) {
                    <tr><td class="text-start">{{ c.weekStart | date:'d MMM y' }}</td><td>{{ c.installs }}</td>
                      @for (r of c.retained; track $index) { <td [style.background]="'rgba(194,65,12,' + r * 0.8 + ')'" [class.text-white]="r > 0.5">{{ r | percent:'1.0-0' }}</td> }</tr>
                  } @empty { <tr><td [attr.colspan]="weekCols.length + 2" class="text-secondary py-4">No events in the last 8 weeks.</td></tr> }
                </tbody>
              </table>
            </div>
          </div>
        }
      }
    }`,
})
export class AnalyticsPage implements OnInit {
  private api = inject(ApiService);
  private toasts = inject(ToastService);
  tabs = ['Explorer', 'Funnel', 'Retention'] as const;
  tab = signal<'Explorer' | 'Funnel' | 'Retention'>('Explorer');
  apps = signal<MiniApp[]>([]);
  names = signal<string[]>([]);
  screens = signal<string[]>([]);
  events = signal<Page<AnalyticsEvent> | null>(null);
  funnel = signal<FunnelStep[] | null>(null);
  cohorts = signal<Cohort[]>([]);
  weekCols = [0, 1, 2, 3, 4, 5, 6, 7];
  appId: number | null = null;
  name = '';
  installId = '';
  perPage = 25;
  steps: string[] = [];
  withinSession = false;
  screen = '';

  ngOnInit(): void {
    this.api.get<Page<MiniApp>>('mini-apps', {size: 100}).subscribe(p => {
      this.apps.set(p.content);
      if (p.content.length) {
        this.appId = p.content[0].id;
        this.selectApp();
      }
    });
  }

  selectApp(): void {
    this.name = '';
    this.funnel.set(null);
    this.api.get<{names: string[]; screens: string[]}>('events/names', {miniAppId: this.appId}).subscribe(r => {
      this.names.set(r.names);
      this.screens.set(r.screens);
      this.steps = r.names.slice(0, 2);
    });
    this.explore(0);
    this.runRetention();
  }

  explore(page: number): void {
    this.api.get<Page<AnalyticsEvent>>('events', {miniAppId: this.appId, name: this.name, installId: this.installId.trim(), page, perPage: this.perPage})
      .subscribe(p => this.events.set(p));
  }

  runFunnel(): void {
    if (new Set(this.steps).size < 2) {
      this.toasts.info('Choose different steps', 'A funnel needs at least two different events.');
    }
    this.api.get<FunnelStep[]>('events/funnel', {miniAppId: this.appId, steps: this.steps.join(','), withinSession: this.withinSession})
      .subscribe(f => this.funnel.set(f));
  }

  runRetention(): void {
    this.api.get<Cohort[]>('events/retention', {miniAppId: this.appId, screen: this.screen, weeks: 8}).subscribe(c => this.cohorts.set(c));
  }
}
