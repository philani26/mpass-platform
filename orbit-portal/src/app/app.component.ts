import {Component, inject} from '@angular/core';
import {RouterOutlet} from '@angular/router';

import {ToastService} from './core/toast.service';

/** Root: the routed page plus the toast stack. */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  template: `
    <router-outlet></router-outlet>
    <div class="toast-stack" aria-live="polite">
      @for (t of toasts.toasts(); track t.id) {
        <div class="toast show align-items-center text-bg-{{ t.tone }} border-0" role="status">
          <div class="d-flex">
            <div class="toast-body"><strong>{{ t.title }}</strong>@if (t.message) {<div class="small">{{ t.message }}</div>}</div>
            <button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Close" (click)="toasts.dismiss(t.id)"></button>
          </div>
        </div>
      }
    </div>`,
})
export class AppComponent {
  toasts = inject(ToastService);
}
