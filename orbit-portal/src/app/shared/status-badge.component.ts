import {Component, Input} from '@angular/core';

const TONES: Record<string, string> = {
  PUBLISHED: 'success', SENT: 'success', SUCCEEDED: 'success', ACTIVE: 'success', ADMIN: 'primary', PRODUCTION: 'primary',
  DRAFT: 'secondary', SCHEDULED: 'info', QUEUED: 'info', RUNNING: 'warning', DEVELOPMENT: 'info', DEVELOPER: 'info',
  ARCHIVED: 'secondary', CANCELLED: 'secondary', FAILED: 'danger', INACTIVE: 'danger',
  EMAIL: 'primary', SMS: 'info', PUSH: 'warning', WHATSAPP: 'success',
};

/** A soft coloured pill (with dot) for enum values: status, role, channel… Colour is always paired with text. */
@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `@if (value !== null && value !== undefined && value !== '') {
    <span class="badge-soft badge-soft-{{ tone }}">{{ label }}</span>
  }`,
})
export class StatusBadgeComponent {
  @Input() value: unknown;

  get tone(): string {
    return TONES[String(this.value)] || 'secondary';
  }

  get label(): string {
    const text = String(this.value).replace(/_/g, ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  }
}
