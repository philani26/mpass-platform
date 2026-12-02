import {DatePipe, NgClass} from '@angular/common';
import {Component, Input, OnChanges, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router, RouterLink} from '@angular/router';
import {Subject, debounceTime} from 'rxjs';

import {ApiService} from '../core/api.service';
import {AuthService} from '../core/auth.service';
import {Page} from '../core/models';
import {Column, Option, ResourceConfig} from './resource';
import {StatusBadgeComponent} from './status-badge.component';

/** Generic list: title, search, filters, table and pager for one ResourceConfig. */
@Component({
  selector: 'app-resource-list',
  standalone: true,
  imports: [FormsModule, RouterLink, DatePipe, NgClass, StatusBadgeComponent],
  template: `
    <div class="d-flex flex-wrap align-items-end justify-content-between gap-3 mb-4">
      <div>
        <h1 class="page-title h3">{{ config.title }}</h1>
        @if (config.subtitle) { <p class="page-sub">{{ config.subtitle }}</p> }
      </div>
      @if (canWrite()) {
        <a class="btn btn-primary" [routerLink]="[config.detailRoute, 'new']"><i class="bi bi-plus-lg me-1"></i>New {{ config.singular }}</a>
      }
    </div>

    <div class="card overflow-hidden">
      <div class="card-body border-bottom d-flex flex-wrap align-items-center gap-2 py-3">
        <div class="search-box">
          <i class="bi bi-search" aria-hidden="true"></i>
          <input class="form-control" type="search" [placeholder]="config.searchPlaceholder || 'Search'"
                 [ngModel]="keyword" (ngModelChange)="search$.next($event)" aria-label="Search">
        </div>
        @for (f of config.filters || []; track f.key) {
          <select class="form-select w-auto" [attr.aria-label]="f.label" [ngModel]="filters[f.key] || ''" (ngModelChange)="setFilter(f.key, $event)">
            <option value="">{{ f.label }}: all</option>
            @for (o of filterOptions()[f.key] || []; track o.value) { <option [value]="o.value">{{ o.label }}</option> }
          </select>
        }
      </div>

      <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
          <thead><tr>@for (c of config.columns; track c.key) { <th>{{ c.label }}</th> }</tr></thead>
          <tbody>
            @if (page(); as p) {
              @for (row of p.content; track row['id']) {
                <tr (click)="open(row)">
                  @for (c of config.columns; track c.key) {
                    <td>
                      @switch (c.type) {
                        @case ('badge') { <app-status-badge [value]="value(row, c)"></app-status-badge> }
                        @case ('bool') {
                          <i class="bi" [ngClass]="value(row, c) ? 'bi-check-circle-fill text-success' : 'bi-dash-circle text-secondary'" aria-hidden="true"></i>
                          <span class="visually-hidden">{{ value(row, c) ? 'Yes' : 'No' }}</span>
                        }
                        @case ('date') { {{ $any(value(row, c)) | date:'mediumDate' }} }
                        @case ('datetime') { {{ $any(value(row, c)) | date:'medium' }} }
                        @case ('image') {
                          @if (value(row, c)) { <img class="avatar" [src]="file(value(row, c))" alt=""> } @else { <span class="avatar"><i class="bi bi-image"></i></span> }
                        }
                        @default { {{ value(row, c) ?? '—' }} }
                      }
                    </td>
                  }
                </tr>
              } @empty {
                <tr><td [attr.colspan]="config.columns.length">
                  <div class="empty-state">
                    <span class="icon-tile"><i class="bi bi-inbox" aria-hidden="true"></i></span>
                    <h3>{{ keyword ? 'No matches' : 'No ' + config.title.toLowerCase() + ' yet' }}</h3>
                    <p class="mb-3">{{ keyword ? 'Try a different search.' : (config.subtitle || '') }}</p>
                    @if (canWrite() && !keyword) {
                      <a class="btn btn-primary btn-sm" [routerLink]="[config.detailRoute, 'new']" (click)="$event.stopPropagation()"><i class="bi bi-plus-lg me-1"></i>New {{ config.singular }}</a>
                    }
                  </div>
                </td></tr>
              }
            } @else {
              <tr><td [attr.colspan]="config.columns.length" class="text-center py-5"><span class="spinner-border spinner-border-sm text-primary"></span></td></tr>
            }
          </tbody>
        </table>
      </div>

      @if (page(); as p) {
        @if (p.totalPages > 1) {
          <div class="card-footer bg-white d-flex justify-content-between align-items-center">
            <small class="text-secondary">{{ p.totalElements }} {{ config.title.toLowerCase() }} · page {{ p.page + 1 }} of {{ p.totalPages }}</small>
            <div class="btn-group">
              <button class="btn btn-outline-secondary btn-sm" [disabled]="p.page === 0" (click)="go(p.page - 1)"><i class="bi bi-chevron-left"></i></button>
              <button class="btn btn-outline-secondary btn-sm" [disabled]="p.page + 1 >= p.totalPages" (click)="go(p.page + 1)"><i class="bi bi-chevron-right"></i></button>
            </div>
          </div>
        }
      }
    </div>`,
})
export class ResourceListComponent implements OnChanges {
  @Input({required: true}) config!: ResourceConfig;

  private api = inject(ApiService);
  private auth = inject(AuthService);
  private router = inject(Router);

  page = signal<Page<Record<string, unknown>> | null>(null);
  filterOptions = signal<Record<string, Option[]>>({});
  keyword = '';
  filters: Record<string, string> = {};
  search$ = new Subject<string>();

  constructor() {
    this.search$.pipe(debounceTime(300)).subscribe(k => {
      this.keyword = k;
      this.go(0);
    });
  }

  ngOnChanges(): void {
    this.keyword = '';
    this.filters = {};
    this.page.set(null);
    this.loadFilterOptions();
    this.go(0);
  }

  canWrite(): boolean {
    return this.config.writers === 'all' || this.auth.isAdmin();
  }

  go(page: number): void {
    this.api.get<Page<Record<string, unknown>>>(this.config.path, {keyword: this.keyword, page, size: 20, ...this.filters})
      .subscribe({next: p => this.page.set(p), error: () => this.page.set({content: [], totalElements: 0, totalPages: 0, page: 0, size: 20})});
  }

  setFilter(key: string, value: string): void {
    this.filters = {...this.filters, [key]: value};
    this.go(0);
  }

  open(row: Record<string, unknown>): void {
    this.router.navigate([this.config.detailRoute, row['id']]);
  }

  value(row: Record<string, unknown>, c: Column): unknown {
    return row[c.key];
  }

  file(path: unknown): string | null {
    return ApiService.fileUrl(path as string);
  }

  private loadFilterOptions(): void {
    const result: Record<string, Option[]> = {};
    for (const f of this.config.filters || []) {
      if (f.options) {
        result[f.key] = f.options;
      } else if (f.optionsFrom) {
        const from = f.optionsFrom;
        this.api.get<Page<Record<string, unknown>>>(from.path, {size: 100}).subscribe(p =>
          this.filterOptions.update(o => ({...o, [f.key]: p.content.map(i => ({value: i['id'] as number, label: String(i[from.labelKey])}))})));
      }
    }
    this.filterOptions.set(result);
  }
}
