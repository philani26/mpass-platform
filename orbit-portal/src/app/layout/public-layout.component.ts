import {Component, inject} from '@angular/core';
import {RouterLink, RouterLinkActive, RouterOutlet} from '@angular/router';

import {AuthService} from '../core/auth.service';

/** Public website frame: glass navbar, page, dark footer. */
@Component({
  selector: 'app-public-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <a class="visually-hidden-focusable position-absolute top-0 start-0 m-2 btn btn-light" href="#content">Skip to content</a>
    <nav class="navbar navbar-expand-lg site-nav border-bottom sticky-top py-2" aria-label="Main">
      <div class="container">
        <a class="navbar-brand app-brand fs-5" routerLink="/"><span class="mark"><i class="bi bi-globe2" aria-hidden="true"></i></span>Orbit</a>
        <button class="navbar-toggler border-0" type="button" data-bs-toggle="collapse" data-bs-target="#publicNav" aria-controls="publicNav"
                aria-expanded="false" aria-label="Toggle navigation"><span class="navbar-toggler-icon"></span></button>
        <div class="collapse navbar-collapse" id="publicNav">
          <ul class="navbar-nav mx-auto gap-lg-1">
            @for (l of links; track l.path) {
              <li class="nav-item"><a class="nav-link" [routerLink]="l.path" routerLinkActive="active" ariaCurrentWhenActive="page">{{ l.label }}</a></li>
            }
          </ul>
          <div class="d-flex gap-2 py-2 py-lg-0">
            @if (auth.isSignedIn()) {
              <a class="btn btn-primary" routerLink="/dashboard">Open console <i class="bi bi-arrow-right ms-1"></i></a>
            } @else {
              <a class="btn btn-outline-secondary" routerLink="/login">Sign in</a>
              <a class="btn btn-primary" routerLink="/register">Get started</a>
            }
          </div>
        </div>
      </div>
    </nav>

    <main id="content"><router-outlet></router-outlet></main>

    <footer class="site-footer mt-5">
      <div class="container py-5">
        <div class="row g-4">
          <div class="col-lg-4">
            <div class="app-brand fs-5 text-white"><span class="mark"><i class="bi bi-globe2" aria-hidden="true"></i></span>Orbit</div>
            <p class="small mt-3 mb-0" style="max-width: 320px">One super app. Endless mini apps. Build, publish and run digital services for your users from one platform.</p>
          </div>
          @for (col of footer; track col.title) {
            <div class="col-6 col-lg-2">
              <h6 class="mb-3">{{ col.title }}</h6>
              <ul class="list-unstyled small d-grid gap-2 mb-0">
                @for (l of col.links; track l.path) { <li><a [routerLink]="l.path">{{ l.label }}</a></li> }
              </ul>
            </div>
          }
        </div>
        <hr class="border-secondary opacity-25 my-4">
        <p class="small mb-0">© {{ year }} Orbit. All rights reserved.</p>
      </div>
    </footer>`,
})
export class PublicLayoutComponent {
  auth = inject(AuthService);
  year = new Date().getFullYear();
  links = [
    {path: '/what-is-orbit', label: 'What is Orbit'},
    {path: '/how-it-works', label: 'How it works'},
    {path: '/benefits', label: 'Benefits'},
    {path: '/developer-docs', label: 'Developers'},
    {path: '/contact', label: 'Contact'},
  ];
  footer = [
    {title: 'Platform', links: [{path: '/what-is-orbit', label: 'What is Orbit'}, {path: '/how-it-works', label: 'How it works'}, {path: '/benefits', label: 'Benefits'}]},
    {title: 'Developers', links: [{path: '/developer-docs', label: 'Developer docs'}, {path: '/register', label: 'Create account'}, {path: '/login', label: 'Sign in'}]},
    {title: 'Company', links: [{path: '/contact', label: 'Contact us'}, {path: '/terms-of-use', label: 'Terms of use'}, {path: '/privacy-policy', label: 'Privacy policy'}]},
  ];
}
