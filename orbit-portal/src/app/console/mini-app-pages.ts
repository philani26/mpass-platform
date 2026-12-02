import {DatePipe, DecimalPipe} from '@angular/common';
import {Component, inject, signal} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {map} from 'rxjs';

import {API, ApiService} from '../core/api.service';
import {Build, MiniApp, Page, Version} from '../core/models';
import {ToastService} from '../core/toast.service';
import {ResourceConfig} from '../shared/resource';
import {ResourceFormComponent} from '../shared/resource-form.component';
import {StatusBadgeComponent} from '../shared/status-badge.component';
import {RESOURCES} from './resources';

/** /mini-app/:id — the mini app form, its SDK API key and its versions. */
@Component({
  selector: 'app-mini-app-page',
  standalone: true,
  imports: [ResourceFormComponent, RouterLink, DatePipe, StatusBadgeComponent],
  template: `
    <div style="max-width: 1100px">
      <app-resource-form [config]="config" [id]="id()" (loadedRecord)="loaded($event)" (saved)="loaded($event)"></app-resource-form>

      @if (app(); as a) {
        <div class="row g-4 mt-1">
          <div class="col-lg-7">
            <div class="card h-100">
              <div class="card-header bg-white d-flex justify-content-between align-items-center">
                <h2 class="h6 fw-bold mb-0">Versions</h2>
                <a class="btn btn-sm btn-primary" [routerLink]="['/version', 'new']" [queryParams]="{miniAppId: a.id}"><i class="bi bi-plus-lg me-1"></i>New version</a>
              </div>
              <div class="list-group list-group-flush">
                @for (v of versions(); track v.id) {
                  <a class="list-group-item list-group-item-action d-flex justify-content-between align-items-center" [routerLink]="['/version', v.id]">
                    <span><b>v{{ v.versionNumber }}</b> · {{ v.displayTitle }} <small class="text-secondary">({{ v.mode.toLowerCase() }})</small></span>
                    <span class="d-flex gap-2 align-items-center"><app-status-badge [value]="v.status"></app-status-badge><small class="text-secondary">{{ v.createdAt | date:'mediumDate' }}</small></span>
                  </a>
                } @empty {
                  <div class="list-group-item text-secondary text-center py-4">No versions yet.</div>
                }
              </div>
            </div>
          </div>
          <div class="col-lg-5">
            <div class="card h-100">
              <div class="card-header bg-white"><h2 class="h6 fw-bold mb-0">SDK API key</h2></div>
              <div class="card-body">
                <p class="small text-secondary">The mini app sends this key in the <code>X-Api-Key</code> header when it reports events and opens.</p>
                <div class="input-group">
                  <input class="form-control font-monospace small" [value]="a.apiKey" readonly aria-label="API key">
                  <button class="btn btn-outline-secondary" type="button" (click)="copy(a.apiKey)" title="Copy"><i class="bi bi-clipboard"></i></button>
                </div>
                <button class="btn btn-link btn-sm px-0 mt-2 text-danger" type="button" (click)="rotate()"><i class="bi bi-arrow-repeat me-1"></i>Issue a new key</button>
                <hr>
                <div class="small text-secondary">Latest version: <b>{{ a.latestVersion ? 'v' + a.latestVersion : '—' }}</b> · Repository token: <b>{{ a.hasAccessToken ? 'stored' : 'none' }}</b></div>
              </div>
            </div>
          </div>
        </div>
      }
    </div>`,
})
export class MiniAppPage {
  private route = inject(ActivatedRoute);
  private api = inject(ApiService);
  private toasts = inject(ToastService);
  config = RESOURCES['miniApps'];
  id = toSignal(this.route.paramMap.pipe(map(p => p.get('id') || 'new')), {requireSync: true});
  app = signal<MiniApp | null>(null);
  versions = signal<Version[]>([]);

  loaded(record: Record<string, unknown>): void {
    const app = record as unknown as MiniApp;
    this.app.set(app);
    this.api.get<Page<Version>>('versions', {miniAppId: app.id, size: 50}).subscribe(p => this.versions.set(p.content));
  }

  copy(text: string): void {
    navigator.clipboard?.writeText(text).then(() => this.toasts.success('API key copied'));
  }

  rotate(): void {
    if (confirm('Issue a new API key? The current key stops working immediately.')) {
      this.api.post<MiniApp>(`mini-apps/${this.app()!.id}/api-key`).subscribe(a => {
        this.app.set(a);
        this.toasts.success('New API key issued');
      });
    }
  }
}

/** /version/:id — a version: details and publish/archive, its package, and builds. */
@Component({
  selector: 'app-version-page',
  standalone: true,
  imports: [ResourceFormComponent, DatePipe, DecimalPipe, StatusBadgeComponent],
  template: `
    <div style="max-width: 1100px">
      <app-resource-form [config]="config()" [id]="id()" (loadedRecord)="loaded($event)" (saved)="loaded($event)"></app-resource-form>

      @if (version(); as v) {
        <div class="row g-4 mt-1">
          <div class="col-lg-5">
            <div class="card h-100">
              <div class="card-header bg-white"><h2 class="h6 fw-bold mb-0">Package</h2></div>
              <div class="card-body">
                @if (v.packageName) {
                  <p class="mb-2"><i class="bi bi-file-zip me-1"></i><b>{{ v.packageName }}</b> <small class="text-secondary">({{ (v.packageSize || 0) / 1024 | number:'1.0-0' }} KB)</small></p>
                } @else {
                  <p class="text-secondary">No package yet. Upload the packaged mini app (.zip) or run a build.</p>
                }
                @if (v.status === 'DRAFT') {
                  <label class="form-label small" for="pkg">{{ v.packageName ? 'Replace package' : 'Upload package' }}</label>
                  <input class="form-control" id="pkg" type="file" accept=".zip" (change)="upload($event)" [disabled]="uploading()">
                  @if (uploading()) { <div class="small text-secondary mt-2"><span class="spinner-border spinner-border-sm me-1"></span>Uploading…</div> }
                }
                @if (v.status === 'PUBLISHED' && v.downloadUrl) {
                  <a class="btn btn-outline-primary btn-sm mt-2" [href]="downloadHref(v)"><i class="bi bi-download me-1"></i>Download published package</a>
                }
                @if (v.publishedAt) { <p class="small text-secondary mt-3 mb-0">Published {{ v.publishedAt | date:'medium' }}</p> }
              </div>
            </div>
          </div>
          <div class="col-lg-7">
            <div class="card h-100">
              <div class="card-header bg-white d-flex justify-content-between align-items-center">
                <h2 class="h6 fw-bold mb-0">Builds</h2>
                @if (v.status === 'DRAFT') { <button class="btn btn-sm btn-outline-primary" (click)="queueBuild()"><i class="bi bi-hammer me-1"></i>Build from repository</button> }
              </div>
              <div class="list-group list-group-flush">
                @for (b of builds(); track b.id) {
                  <div class="list-group-item">
                    <div class="d-flex justify-content-between align-items-center">
                      <span><app-status-badge [value]="b.status"></app-status-badge> <small class="text-secondary ms-2">{{ b.createdAt | date:'medium' }}</small></span>
                      <span class="d-flex gap-2">
                        <button class="btn btn-sm btn-link" (click)="openLog.set(openLog() === b.id ? null : b.id)">{{ openLog() === b.id ? 'Hide log' : 'Log' }}</button>
                        @if (b.status === 'QUEUED' || b.status === 'RUNNING') { <button class="btn btn-sm btn-outline-danger" (click)="cancel(b)">Cancel</button> }
                      </span>
                    </div>
                    @if (openLog() === b.id) { <pre class="log mt-2 mb-0">{{ b.log || 'No output yet.' }}</pre> }
                  </div>
                } @empty {
                  <div class="list-group-item text-secondary text-center py-4">No builds. Queued builds are picked up by the build agent.</div>
                }
              </div>
            </div>
          </div>
        </div>
      }
    </div>`,
})
export class VersionPage {
  private route = inject(ActivatedRoute);
  private api = inject(ApiService);
  private toasts = inject(ToastService);
  id = toSignal(this.route.paramMap.pipe(map(p => p.get('id') || 'new')), {requireSync: true});
  version = signal<Version | null>(null);
  builds = signal<Build[]>([]);
  uploading = signal(false);
  openLog = signal<number | null>(null);

  config = toSignal(this.route.queryParamMap.pipe(map(q => this.makeConfig(Number(q.get('miniAppId')) || null))), {requireSync: true});

  private makeConfig(miniAppId: number | null): ResourceConfig {
    const back = miniAppId ? `/mini-app/${miniAppId}` : '/mini-apps';
    return {
      path: 'versions', title: 'Mini app', singular: 'version', listRoute: back, detailRoute: '/version', writers: 'all', columns: [],
      defaults: {miniAppId, mode: 'DEVELOPMENT', email: false, sms: false, whatsapp: false, appPush: true},
      locked: v => v['status'] !== 'DRAFT',
      actions: [
        {label: 'Publish', action: 'publish', icon: 'bi-rocket-takeoff', tone: 'success', when: v => v['status'] === 'DRAFT',
          confirm: 'Publish this version? It becomes the one the super app downloads, and users are notified on the chosen channels.', done: 'Version published'},
        {label: 'Archive', action: 'archive', icon: 'bi-archive', tone: 'outline-secondary', when: v => v['status'] === 'PUBLISHED',
          confirm: 'Archive this version? The super app stops downloading it.', done: 'Version archived'},
      ],
      fields: [
        {key: 'displayTitle', label: 'Display title', type: 'text', required: true},
        {key: 'mode', label: 'Mode', type: 'select', required: true, options: [{value: 'DEVELOPMENT', label: 'Development'}, {value: 'PRODUCTION', label: 'Production'}]},
        {key: 'releaseNotes', label: 'Release notes', type: 'textarea', col: 12},
        {key: 'appPush', label: 'Announce by app push', type: 'checkbox', col: 3},
        {key: 'email', label: 'E-mail', type: 'checkbox', col: 3},
        {key: 'sms', label: 'SMS', type: 'checkbox', col: 3},
        {key: 'whatsapp', label: 'WhatsApp', type: 'checkbox', col: 3},
      ],
    };
  }

  loaded(record: Record<string, unknown>): void {
    const v = record as unknown as Version;
    this.version.set(v);
    const current = this.config();
    if (current.listRoute === '/mini-apps') {
      current.listRoute = `/mini-app/${v.miniAppId}`;
    }
    this.loadBuilds();
  }

  upload(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) {
      return;
    }
    this.uploading.set(true);
    this.api.upload<Version>(`versions/${this.version()!.id}/package`, file).subscribe({
      next: v => {
        this.uploading.set(false);
        this.version.set(v);
        this.toasts.success('Package uploaded');
      },
      error: () => this.uploading.set(false),
    });
  }

  queueBuild(): void {
    this.api.post<Build>(`versions/${this.version()!.id}/builds`).subscribe(() => {
      this.toasts.success('Build queued');
      this.loadBuilds();
    });
  }

  cancel(b: Build): void {
    this.api.post<Build>(`builds/${b.id}/cancel`).subscribe(() => this.loadBuilds());
  }

  downloadHref(v: Version): string {
    return `${API}/${v.downloadUrl}`;
  }

  private loadBuilds(): void {
    this.api.get<Page<Build>>('builds', {versionId: this.version()!.id, size: 20}).subscribe(p => this.builds.set(p.content));
  }
}
