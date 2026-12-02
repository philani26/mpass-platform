import {Injectable, signal} from '@angular/core';

export interface Toast {
  id: number;
  tone: 'success' | 'danger' | 'info';
  title: string;
  message?: string;
}

/** Bottom-right notifications. */
@Injectable({providedIn: 'root'})
export class ToastService {
  readonly toasts = signal<Toast[]>([]);
  private next = 1;

  success(title: string, message?: string): void {
    this.push('success', title, message);
  }

  error(title: string, message?: string): void {
    this.push('danger', title, message);
  }

  info(title: string, message?: string): void {
    this.push('info', title, message);
  }

  dismiss(id: number): void {
    this.toasts.update(list => list.filter(t => t.id !== id));
  }

  private push(tone: Toast['tone'], title: string, message?: string): void {
    const id = this.next++;
    this.toasts.update(list => [...list, {id, tone, title, message}]);
    setTimeout(() => this.dismiss(id), tone === 'danger' ? 7000 : 4000);
  }
}
