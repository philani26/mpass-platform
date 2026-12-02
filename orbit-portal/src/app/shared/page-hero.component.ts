import {Component, Input} from '@angular/core';

/** Header band for the inner public pages: kicker, title and lead. */
@Component({
  selector: 'app-page-hero',
  standalone: true,
  template: `
    <header class="page-hero">
      <div class="container">
        <span class="kicker">{{ kicker }}</span>
        <h1 class="display-6 fw-bold mt-2 mb-2">{{ title }}</h1>
        <p class="lead text-secondary mb-0" style="max-width: 720px">{{ lead }}</p>
      </div>
    </header>`,
})
export class PageHeroComponent {
  @Input() kicker = '';
  @Input() title = '';
  @Input() lead = '';
}
