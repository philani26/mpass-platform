import {Component, EventEmitter, Input, OnChanges, Output, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router} from '@angular/router';

import {ApiService} from '../core/api.service';
import {AuthService} from '../core/auth.service';
import {fieldErrors} from '../core/http.interceptor';
import {Page} from '../core/models';
import {ToastService} from '../core/toast.service';
import {Field, Option, RecordAction, ResourceConfig} from './resource';
import {StatusBadgeComponent} from './status-badge.component';

type Model = Record<string, unknown>;

/**
 * Generic create / edit form for one ResourceConfig. {@code id} = "new" creates. With {@code singletonPath} it edits a
 * single record at that path (e.g. "users/profile").
 */
@Component({
  selector: 'app-resource-form',
  standalone: true,
  imports: [FormsModule, StatusBadgeComponent],
  template: `
    <div class="d-flex flex-wrap align-items-center justify-content-between gap-3 mb-4">
      <div>
        @if (!singletonPath) {
          <button class="btn btn-link px-0 text-decoration-none" type="button" (click)="back()"><i class="bi bi-arrow-left me-1"></i>{{ config.title }}</button>
        }
        <h1 class="page-title h3">{{ heading || (isNew ? 'New ' + config.singular : (title() || config.singular)) }}</h1>
        @if (model()['status']) { <app-status-badge [value]="model()['status']"></app-status-badge> }
      </div>
      <div class="d-flex flex-wrap gap-2">
        @for (a of visibleActions(); track a.action) {
          <button type="button" class="btn btn-{{ a.tone || 'outline-secondary' }}" [disabled]="busy()" (click)="run(a)"><i class="bi {{ a.icon }} me-1"></i>{{ a.label }}</button>
        }
        @if (!isNew && !singletonPath && config.canDelete !== false && canWrite() && !locked()) {
          <button type="button" class="btn btn-outline-danger" [disabled]="busy()" (click)="remove()"><i class="bi bi-trash me-1"></i>Delete</button>
        }
      </div>
    </div>

    @if (loaded()) {
      <form class="card" (ngSubmit)="save()" #f="ngForm" novalidate>
        <div class="card-body">
          <div class="row g-3">
            @for (field of visibleFields(); track field.key + (field.only || '')) {
              <div class="col-12" [class]="'col-md-' + (field.col || 6)">
                @switch (field.type) {
                  @case ('checkbox') {
                    <div class="form-check form-switch mt-md-4">
                      <input class="form-check-input" type="checkbox" role="switch" [id]="field.key" [name]="field.key"
                             [ngModel]="model()[field.key]" (ngModelChange)="set(field.key, $event)" [disabled]="readonly(field)">
                      <label class="form-check-label" [for]="field.key">{{ field.label }}</label>
                    </div>
                  }
                  @case ('image') {
                    <label class="form-label">{{ field.label }}</label>
                    <div class="d-flex align-items-center gap-3">
                      @if (model()[field.key]) { <img [src]="file(model()[field.key])" alt="" class="rounded border" style="width:64px;height:64px;object-fit:cover"> }
                      @else { <span class="avatar" style="width:64px;height:64px;border-radius:.6rem"><i class="bi bi-image fs-4"></i></span> }
                      <div>
                        <input class="form-control form-control-sm" type="file" accept="image/*" (change)="upload(field.key, $event)" [disabled]="readonly(field)">
                        @if (model()[field.key] && !readonly(field)) { <button type="button" class="btn btn-link btn-sm px-0" (click)="set(field.key, null)">Remove</button> }
                      </div>
                    </div>
                  }
                  @default {
                    <label class="form-label" [for]="field.key">{{ field.label }}@if (field.required) {<span class="text-danger"> *</span>}</label>
                    @switch (field.type) {
                      @case ('textarea') {
                        <textarea class="form-control" rows="4" [id]="field.key" [name]="field.key" [placeholder]="field.placeholder || ''"
                                  [class.is-invalid]="errors()[field.key]" [ngModel]="model()[field.key]" (ngModelChange)="set(field.key, $event)"
                                  [required]="!!field.required" [disabled]="readonly(field)"></textarea>
                      }
                      @case ('select') {
                        <select class="form-select" [id]="field.key" [name]="field.key" [class.is-invalid]="errors()[field.key]"
                                [ngModel]="model()[field.key] ?? null" (ngModelChange)="set(field.key, $event)" [required]="!!field.required" [disabled]="readonly(field)">
                          @if (!field.required || field.optionsFrom) { <option [ngValue]="null">{{ field.optionsFrom?.emptyLabel || 'Select…' }}</option> }
                          @for (o of options()[field.key] || field.options || []; track o.value) { <option [ngValue]="o.value">{{ o.label }}</option> }
                        </select>
                      }
                      @default {
                        <input class="form-control" [type]="inputType(field)" [id]="field.key" [name]="field.key" [placeholder]="field.placeholder || ''"
                               [class.is-invalid]="errors()[field.key]" [ngModel]="model()[field.key]" (ngModelChange)="set(field.key, $event)"
                               [required]="!!field.required" [disabled]="readonly(field)" [attr.autocomplete]="field.type === 'password' ? 'new-password' : null">
                      }
                    }
                    @if (errors()[field.key]) { <div class="invalid-feedback d-block">{{ errors()[field.key] }}</div> }
                    @else if (field.hint) { <div class="form-text">{{ field.hint }}</div> }
                  }
                }
              </div>
            }
          </div>
        </div>
        @if (canWrite() && !locked()) {
          <div class="card-footer bg-white d-flex justify-content-end gap-2">
            @if (!singletonPath) { <button type="button" class="btn btn-outline-secondary" (click)="back()">Cancel</button> }
            <button class="btn btn-primary" type="submit" [disabled]="busy()">
              @if (busy()) { <span class="spinner-border spinner-border-sm me-1"></span> } Save
            </button>
          </div>
        }
      </form>
    } @else {
      <div class="text-center py-5"><span class="spinner-border text-primary"></span></div>
    }`,
})
export class ResourceFormComponent implements OnChanges {
  @Input({required: true}) config!: ResourceConfig;
  @Input() id: string | number = 'new';
  @Input() singletonPath?: string;
  @Input() heading?: string;
  /** Emits the saved record (create or update). */
  @Output() saved = new EventEmitter<Model>();
  /** Emits the record whenever it is (re)loaded. */
  @Output() loadedRecord = new EventEmitter<Model>();

  private api = inject(ApiService);
  private auth = inject(AuthService);
  private router = inject(Router);
  private toasts = inject(ToastService);

  model = signal<Model>({});
  options = signal<Record<string, Option[]>>({});
  errors = signal<Record<string, string>>({});
  loaded = signal(false);
  busy = signal(false);

  get isNew(): boolean {
    return !this.singletonPath && (this.id === 'new' || this.id === null || this.id === undefined);
  }

  ngOnChanges(): void {
    this.errors.set({});
    this.loadOptions();
    if (this.isNew) {
      this.model.set({...(this.config.defaults || {})});
      this.loaded.set(true);
      return;
    }
    this.loaded.set(false);
    this.api.get<Model>(this.singletonPath || `${this.config.path}/${this.id}`).subscribe({
      next: record => {
        this.model.set(record);
        this.loaded.set(true);
        this.loadedRecord.emit(record);
      },
      error: () => this.back(),
    });
  }

  title(): string {
    const m = this.model();
    return String(m['name'] ?? m['title'] ?? m['displayTitle'] ?? (m['firstName'] ? `${m['firstName']} ${m['lastName']}` : '') ?? '');
  }

  canWrite(): boolean {
    return !!this.singletonPath || this.config.writers === 'all' || this.auth.isAdmin();
  }

  locked(): boolean {
    return !this.isNew && !!this.config.locked?.(this.model());
  }

  visibleFields(): Field[] {
    return this.config.fields.filter(f => (!f.only || (f.only === 'create') === this.isNew) && (!f.adminOnly || this.auth.isAdmin()));
  }

  visibleActions(): RecordAction[] {
    return this.isNew ? [] : (this.config.actions || []).filter(a => !a.when || a.when(this.model()));
  }

  readonly(field: Field): boolean {
    return !!field.readonly || !this.canWrite() || this.locked();
  }

  inputType(field: Field): string {
    return field.type === 'datetime' ? 'datetime-local' : field.type;
  }

  set(key: string, value: unknown): void {
    this.model.update(m => ({...m, [key]: value}));
    if (this.errors()[key]) {
      this.errors.update(e => ({...e, [key]: ''}));
    }
  }

  file(path: unknown): string | null {
    return ApiService.fileUrl(path as string);
  }

  upload(key: string, event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      this.api.upload<{url: string}>('files/images', file).subscribe(r => this.set(key, r.url));
    }
  }

  save(): void {
    const missing = this.visibleFields().filter(f => f.required && f.type !== 'checkbox' && (this.model()[f.key] === null || this.model()[f.key] === undefined || this.model()[f.key] === ''));
    if (missing.length) {
      this.errors.set(Object.fromEntries(missing.map(f => [f.key, `${f.label} is required`])));
      return;
    }
    this.busy.set(true);
    const body = this.model();
    const request = this.singletonPath ? this.api.put<Model>(this.singletonPath, body)
      : this.isNew ? this.api.post<Model>(this.config.path, body) : this.api.put<Model>(`${this.config.path}/${this.id}`, body);
    request.subscribe({
      next: record => {
        this.busy.set(false);
        this.toasts.success(`${this.config.singular.charAt(0).toUpperCase() + this.config.singular.slice(1)} saved`);
        this.saved.emit(record);
        if (this.isNew) {
          this.router.navigate([this.config.detailRoute, record['id']]);
        } else {
          this.model.set(record);
        }
      },
      error: e => {
        this.busy.set(false);
        this.errors.set(fieldErrors(e));
      },
    });
  }

  run(a: RecordAction): void {
    if (a.confirm && !confirm(a.confirm)) {
      return;
    }
    this.busy.set(true);
    this.api.post<Model>(`${this.config.path}/${this.id}/${a.action}`).subscribe({
      next: record => {
        this.busy.set(false);
        this.model.set(record);
        this.loadedRecord.emit(record);
        this.toasts.success(a.done);
      },
      error: () => this.busy.set(false),
    });
  }

  remove(): void {
    if (!confirm(`Delete this ${this.config.singular}? This cannot be undone.`)) {
      return;
    }
    this.busy.set(true);
    this.api.delete(`${this.config.path}/${this.id}`).subscribe({
      next: () => {
        this.toasts.success(`${this.config.singular.charAt(0).toUpperCase() + this.config.singular.slice(1)} deleted`);
        this.back();
      },
      error: () => this.busy.set(false),
    });
  }

  back(): void {
    this.router.navigateByUrl(this.config.listRoute);
  }

  private loadOptions(): void {
    for (const f of this.config.fields) {
      if (f.optionsFrom) {
        const from = f.optionsFrom;
        this.api.get<Page<Model>>(from.path, {size: 100}).subscribe(p =>
          this.options.update(o => ({...o, [f.key]: p.content.map(i => ({value: i['id'] as number, label: String(i[from.labelKey])}))})));
      }
    }
  }
}
