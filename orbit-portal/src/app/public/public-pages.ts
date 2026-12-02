import {DatePipe} from '@angular/common';
import {Component, OnInit, computed, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';

import {ApiService} from '../core/api.service';
import {fieldErrors} from '../core/http.interceptor';
import {PublicCatalogue} from '../core/models';
import {PageHeroComponent} from '../shared/page-hero.component';
import {RevealDirective} from '../shared/reveal.directive';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, RevealDirective, DatePipe],
  template: `
    <section class="hero">
      <div class="container">
        <div class="row align-items-center g-5">
          <div class="col-lg-6">
            <span class="kicker-pill"><span class="pulse-dot"></span>Super app framework</span>
            <h1 class="display-3 mt-3">One app.<br><span class="text-gradient">Endless mini apps.</span></h1>
            <p class="lead mt-3 mb-4">Launch every digital service your users need — wallet, transport, marketplace and more — inside one
              super app, with one login and one team running it.</p>
            <div class="d-flex flex-wrap gap-2">
              <a class="btn btn-primary btn-lg px-4" routerLink="/register">Get started free <i class="bi bi-arrow-right ms-1"></i></a>
              <a class="btn btn-outline-secondary btn-lg px-4" routerLink="/how-it-works">See how it works</a>
            </div>
            <div class="d-flex flex-wrap gap-4 mt-4 small text-secondary">
              <span><i class="bi bi-check-circle-fill text-success me-1"></i>Single sign-on</span>
              <span><i class="bi bi-check-circle-fill text-success me-1"></i>Independent releases</span>
              <span><i class="bi bi-check-circle-fill text-success me-1"></i>Built-in analytics</span>
            </div>
          </div>
          <div class="col-lg-6">
            <div class="position-relative py-3" aria-hidden="true">
              <div class="phone ms-lg-auto me-lg-4">
                <div class="phone-screen">
                  <div class="d-flex justify-content-between align-items-center mb-3">
                    <div><div class="small text-secondary">Your super app</div><div class="fw-bold">Signed in once</div></div>
                    <span class="avatar round text-bg-primary"><i class="bi bi-person"></i></span>
                  </div>
                  <div class="balance mb-4">
                    <div class="small opacity-75">Mini apps live</div>
                    <div class="fs-4 fw-bold">{{ catalogue()?.miniApps?.length ?? '–' }}</div>
                    <div class="small opacity-75 mt-1"><i class="bi bi-broadcast"></i> From the live catalogue</div>
                  </div>
                  <div class="small fw-bold mb-2">Mini apps</div>
                  <div class="app-grid">
                    @for (a of phoneApps(); track a.id; let i = $index) {
                      <div class="app">
                        @if (logo(a.logo); as src) { <span class="p-0 overflow-hidden"><img [src]="src" alt="" class="w-100 h-100" style="object-fit:cover"></span> }
                        @else { <span [style.background]="colour(i)">{{ a.name.charAt(0).toUpperCase() }}</span> }
                        <span class="d-block text-truncate">{{ a.name }}</span>
                      </div>
                    }
                    @if (catalogue() && !phoneApps().length) {
                      <div class="app"><span style="background:#CBD5E1"><i class="bi bi-plus-lg"></i></span>Publish yours</div>
                    }
                  </div>
                </div>
              </div>
              @if (catalogue()?.latestRelease; as r) {
                <div class="float-card d-none d-lg-flex align-items-center gap-2" style="top: 16%; left: 0">
                  <span class="icon-tile success" style="width:2rem;height:2rem;font-size:1rem"><i class="bi bi-rocket-takeoff"></i></span>
                  <div><b>{{ r.miniApp }} v{{ r.versionNumber }}</b><div class="text-secondary">Latest release · {{ r.publishedAt | date:'d MMM y' }}</div></div>
                </div>
              }
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="container py-5" appReveal>
      <p class="text-center kicker mb-4">Live in the catalogue</p>
      @if (catalogue(); as c) {
        @if (c.miniApps.length) {
          <div class="d-flex flex-wrap justify-content-center gap-2">
            @for (a of c.miniApps; track a.id) { <span class="service-chip"><i class="bi bi-grid-3x3-gap" aria-hidden="true"></i>{{ a.name }}</span> }
          </div>
        } @else {
          <p class="text-center text-secondary mb-0">No mini apps are published yet. <a routerLink="/register">Create an account</a> and publish the first one.</p>
        }
      }
    </section>

    <section class="container py-5">
      <div class="text-center mb-5" appReveal>
        <span class="kicker">The platform</span>
        <h2 class="display-6 fw-bold mt-2">Three parts that work together</h2>
        <p class="text-secondary mx-auto" style="max-width: 560px">Everything you need to run an ecosystem of digital services, out of the box.</p>
      </div>
      <div class="bento">
        <div class="span-4" appReveal>
          <div class="card feature feature-dark">
            <span class="icon-tile" style="background: rgba(249,115,22,.2); color: #fff"><i class="bi bi-phone" aria-hidden="true"></i></span>
            <h3>The super app</h3>
            <p style="color:#CBD5E1">A single mobile app your users install once. It handles registration, sign-in, biometrics, push notifications and
              the account for every mini app inside it.</p>
          </div>
        </div>
        <div class="span-2" appReveal>
          <div class="card feature">
            <span class="icon-tile success"><i class="bi bi-grid-3x3-gap" aria-hidden="true"></i></span>
            <h3>Mini apps</h3>
            <p>Lightweight web apps, versioned on their own and downloaded on demand.</p>
          </div>
        </div>
        <div class="span-3" appReveal>
          <div class="card feature">
            <span class="icon-tile violet"><i class="bi bi-speedometer2" aria-hidden="true"></i></span>
            <h3>Admin console</h3>
            <p>Manage mini apps and versions, companies, users, notifications and content for the whole ecosystem.</p>
          </div>
        </div>
        <div class="span-3" appReveal>
          <div class="card feature">
            <span class="icon-tile info"><i class="bi bi-graph-up-arrow" aria-hidden="true"></i></span>
            <h3>Built-in analytics</h3>
            <p>Downloads, opens, custom events, funnels and retention — per mini app, out of the box.</p>
          </div>
        </div>
      </div>
    </section>

    <section class="container py-5">
      <div class="row g-4 align-items-center">
        <div class="col-lg-4" appReveal>
          <span class="kicker">How it works</span>
          <h2 class="fw-bold mt-2">From code to the super app in four steps</h2>
          <p class="text-secondary">No app store release needed for a new mini app version.</p>
          <a class="btn btn-outline-secondary" routerLink="/how-it-works">Read the full flow</a>
        </div>
        <div class="col-lg-8">
          <div class="row g-3">
            @for (s of steps; track s.title; let i = $index) {
              <div class="col-sm-6" appReveal>
                <div class="card card-body h-100 card-lift">
                  <span class="step-number">{{ i + 1 }}</span>
                  <h3 class="h6 fw-bold mt-3 mb-1">{{ s.title }}</h3>
                  <p class="text-secondary small mb-0">{{ s.text }}</p>
                </div>
              </div>
            }
          </div>
        </div>
      </div>
    </section>

    <section class="container py-5" appReveal>
      <div class="cta-band">
        <h2 class="display-6">Ready to build your first mini app?</h2>
        <p class="opacity-75 mx-auto mb-4" style="max-width: 520px">Create a developer account, link it to your company and publish a version in minutes.</p>
        <div class="d-flex flex-wrap gap-2 justify-content-center">
          <a class="btn btn-light btn-lg px-4 fw-semibold" routerLink="/register">Create your account</a>
          <a class="btn btn-outline-light btn-lg px-4" routerLink="/contact">Talk to us</a>
        </div>
      </div>
    </section>`,
})
export class HomePage implements OnInit {
  private api = inject(ApiService);
  catalogue = signal<PublicCatalogue | null>(null);
  phoneApps = computed(() => (this.catalogue()?.miniApps || []).slice(0, 8));
  steps = [
    {title: 'Register & set up your company', text: 'Create a developer account, then create your company or join an existing one.'},
    {title: 'Create the mini app', text: 'Add it to the catalogue with its logo, description and repository settings.'},
    {title: 'Build or upload a version', text: 'Queue a build from the repository or upload the packaged .zip.'},
    {title: 'Publish & measure', text: 'Users get it on demand; opens, events and funnels flow back to the console.'},
  ];
  private palette = ['#C2410C', '#0EA5E9', '#16A34A', '#F59E0B', '#7C3AED', '#2457F5', '#DB2777', '#0F766E'];

  ngOnInit(): void {
    this.api.get<PublicCatalogue>('public/catalogue').subscribe({
      next: c => this.catalogue.set(c),
      error: () => this.catalogue.set({miniApps: [], latestRelease: null}),
    });
  }

  logo(path: string | null): string | null {
    return ApiService.fileUrl(path);
  }

  colour(i: number): string {
    return this.palette[i % this.palette.length];
  }
}

@Component({
  selector: 'app-what-is',
  standalone: true,
  imports: [PageHeroComponent, RouterLink],
  template: `
    <app-page-hero kicker="What is Orbit" title="A super app, built for every mini app" lead="Orbit is a mobile platform as a service: one branded super app that hosts many independent mini apps."></app-page-hero>
    <section class="container py-5 prose">
      <h2>Super apps</h2>
      <p>A super app is a single app that gives people many services — payments, transport, shopping, utilities — behind one sign-in.
        Users install and trust it once; your organisation adds services without asking them to install anything else.</p>
      <h2>Mini apps</h2>
      <p>A mini app is a small web application that runs inside the super app. Teams build it with the web tools they already know,
        package it, and publish versions through the console. The super app downloads the published version and runs it, with access
        to the signed-in user and shared services through the bridge.</p>
      <h2>Why it matters</h2>
      <ul>
        <li>One login and one identity across every service.</li>
        <li>Teams ship independently: a new mini app version does not need a new app store release.</li>
        <li>One place to see usage, send notifications and manage who can do what.</li>
      </ul>
      <a class="btn btn-primary mt-3" routerLink="/how-it-works">How it works <i class="bi bi-arrow-right ms-1"></i></a>
    </section>`,
})
export class WhatIsPage {
}

@Component({
  selector: 'app-how-it-works',
  standalone: true,
  imports: [PageHeroComponent, RouterLink, RevealDirective],
  template: `
    <app-page-hero kicker="How it works" title="From building a mini app to running it in the super app" lead="Six steps from a developer account to measured usage."></app-page-hero>
    <section class="container py-5">
      <div class="row g-4">
        @for (s of steps; track s.title; let i = $index) {
          <div class="col-md-6 col-lg-4" appReveal>
            <div class="card card-body h-100 card-lift p-4">
              <div class="d-flex align-items-center gap-3"><span class="step-number">{{ i + 1 }}</span><span class="icon-tile"><i class="bi {{ s.icon }}" aria-hidden="true"></i></span></div>
              <h2 class="h5 fw-bold mt-3">{{ s.title }}</h2>
              <p class="text-secondary mb-0">{{ s.text }}</p>
            </div>
          </div>
        }
      </div>
      <a class="btn btn-primary mt-4" routerLink="/developer-docs">Read the developer docs <i class="bi bi-arrow-right ms-1"></i></a>
    </section>`,
})
export class HowItWorksPage {
  steps = [
    {icon: 'bi-person-plus', title: 'Register and set up your company', text: 'Create a developer account, then create your company from the dashboard — or ask your company administrator to add you to an existing one.'},
    {icon: 'bi-grid-3x3-gap', title: 'Create the mini app', text: 'Add it to the catalogue with its logo, description and repository settings (branch, install and build commands, output folder).'},
    {icon: 'bi-hammer', title: 'Build or upload a version', text: 'Create a draft version, then queue a build from the repository or upload the packaged .zip yourself.'},
    {icon: 'bi-rocket-takeoff', title: 'Publish', text: 'Publishing makes the version the one the super app downloads, and can announce it by app push, e-mail, SMS or WhatsApp.'},
    {icon: 'bi-phone', title: 'Run inside the super app', text: 'The super app downloads the package on demand and runs it with the signed-in user, sharing services through the bridge.'},
    {icon: 'bi-graph-up-arrow', title: 'Measure', text: 'Downloads, opens and custom events flow back into usage reports, funnels and retention in the console.'},
  ];
}

@Component({
  selector: 'app-benefits',
  standalone: true,
  imports: [PageHeroComponent, RevealDirective],
  template: `
    <app-page-hero kicker="Benefits" title="What everyone gains" lead="Organisations, developers and end users each get something different from one platform."></app-page-hero>
    <section class="container py-5">
      <div class="row g-4">
        @for (g of groups; track g.title) {
          <div class="col-md-4" appReveal>
            <div class="card card-body h-100 p-4 card-lift">
              <span class="icon-tile {{ g.tone }} mb-3"><i class="bi {{ g.icon }}" aria-hidden="true"></i></span>
              <h2 class="h5 fw-bold">{{ g.title }}</h2>
              <ul class="list-unstyled mb-0 d-grid gap-2">
                @for (p of g.points; track p) { <li class="d-flex gap-2"><i class="bi bi-check2 text-success" aria-hidden="true"></i><span class="text-secondary">{{ p }}</span></li> }
              </ul>
            </div>
          </div>
        }
      </div>
    </section>`,
})
export class BenefitsPage {
  groups = [
    {icon: 'bi-building', tone: '', title: 'Organisations', points: ['Launch new services without new app store apps', 'One brand, one login, one support desk', 'Usage and engagement for every service in one console']},
    {icon: 'bi-code-slash', tone: 'violet', title: 'Developers', points: ['Build with ordinary web technology', 'Version and publish independently', 'Built-in analytics events and usage reporting']},
    {icon: 'bi-person-heart', tone: 'success', title: 'End users', points: ['Install one app and sign in once', 'Biometric-secured access to every service', 'New services appear without updates']},
  ];
}

@Component({
  selector: 'app-developer-docs',
  standalone: true,
  imports: [PageHeroComponent, RouterLink],
  template: `
    <app-page-hero kicker="Developers" title="Developer docs" lead="Build a mini app, publish versions, and report usage and analytics events."></app-page-hero>
    <section class="container py-5 prose">
      <h2>1. Get access</h2>
      <p><a routerLink="/register">Register</a>, sign in, and create your company from the dashboard (or ask your company's administrator to add you to it). You can then create and manage that company's mini apps.</p>

      <h2>2. Create the mini app</h2>
      <p>In the console open <b>Mini apps → New mini app</b>. For builds from source, fill in the repository URL, branch, install command
        (e.g. <code>npm ci</code>), build command (e.g. <code>npm run build</code>) and output directory (e.g. <code>dist</code>).
        The mini app page shows its <b>API key</b>, used by the SDK calls below.</p>

      <h2>3. Publish a version</h2>
      <ol>
        <li>Create a draft version with a title, release notes and mode (development or production).</li>
        <li>Upload the packaged mini app as a <code>.zip</code>, or queue a build from the repository.</li>
        <li>Publish. The super app downloads published packages from <code>GET /orbit-api/downloads/{{ '{' }}versionId{{ '}' }}</code>.</li>
      </ol>

      <h2 id="analytics">4. Report usage and events</h2>
      <p>Send the mini app's API key in the <code>X-Api-Key</code> header.</p>
      <pre class="log">POST /orbit-api/version-usage
{{ '{' }} "versionNumber": 3, "installId": "device-install-id" {{ '}' }}

POST /orbit-api/events
{{ '{' }} "events": [
  {{ '{' }} "name": "add_to_cart", "installId": "device-install-id", "sessionId": "s-42",
    "screen": "catalog", "properties": {{ '{' }} "sku": "A1" {{ '}' }} {{ '}' }}
] {{ '}' }}</pre>
      <p>Events appear in <b>Analytics</b> (explorer, funnels, retention); downloads and opens in the <b>Usage report</b>.</p>

      <h2>API reference</h2>
      <p>The full API is documented with OpenAPI at <code>/orbit-api/docs</code> on the API server.</p>
    </section>`,
})
export class DeveloperDocsPage {
}

@Component({
  selector: 'app-contact',
  standalone: true,
  imports: [PageHeroComponent, FormsModule],
  template: `
    <app-page-hero kicker="Contact" title="Talk to us" lead="Tell us about your organisation and the services you want to offer. We will get back to you."></app-page-hero>
    <section class="container py-5">
      <div class="row g-4">
        <div class="col-lg-7">
          @if (sent()) {
            <div class="card card-body p-5 text-center">
              <span class="icon-tile success mx-auto mb-3" style="width:3.5rem;height:3.5rem;font-size:1.6rem"><i class="bi bi-check2" aria-hidden="true"></i></span>
              <h2 class="h4 fw-bold">Thank you</h2>
              <p class="text-secondary mb-0">Your message has been sent. We will be in touch soon.</p>
            </div>
          } @else {
            <form class="card card-body p-4" (ngSubmit)="submit()" novalidate>
              <div class="row g-3">
                <div class="col-sm-6">
                  <label class="form-label" for="name">Name <span class="text-danger">*</span></label>
                  <input class="form-control" id="name" name="name" autocomplete="name" [class.is-invalid]="errors()['name']" [(ngModel)]="model.name">
                  @if (errors()['name']) { <div class="invalid-feedback">{{ errors()['name'] }}</div> }
                </div>
                <div class="col-sm-6">
                  <label class="form-label" for="email">Email <span class="text-danger">*</span></label>
                  <input class="form-control" id="email" name="email" type="email" autocomplete="email" [class.is-invalid]="errors()['email']" [(ngModel)]="model.email">
                  @if (errors()['email']) { <div class="invalid-feedback">{{ errors()['email'] }}</div> }
                </div>
                <div class="col-12">
                  <label class="form-label" for="organisation">Organisation</label>
                  <input class="form-control" id="organisation" name="organisation" autocomplete="organization" [(ngModel)]="model.organisation">
                </div>
                <div class="col-12">
                  <label class="form-label" for="message">Message <span class="text-danger">*</span></label>
                  <textarea class="form-control" id="message" name="message" rows="5" [class.is-invalid]="errors()['message']" [(ngModel)]="model.message"></textarea>
                  @if (errors()['message']) { <div class="invalid-feedback">{{ errors()['message'] }}</div> }
                </div>
              </div>
              <button class="btn btn-primary mt-4 align-self-start px-4" type="submit" [disabled]="busy()">
                @if (busy()) { <span class="spinner-border spinner-border-sm me-1"></span> } Send message
              </button>
            </form>
          }
        </div>
        <div class="col-lg-5">
          <div class="card card-body p-4 h-100" style="background: var(--mp-gradient-soft)">
            <h2 class="h5 fw-bold">What happens next</h2>
            <ul class="list-unstyled d-grid gap-3 mt-3 mb-0">
              <li class="d-flex gap-3"><span class="icon-tile"><i class="bi bi-inbox" aria-hidden="true"></i></span><div><b>It reaches the team</b><div class="text-secondary small">Your message goes straight to the Orbit administrators.</div></div></li>
              <li class="d-flex gap-3"><span class="icon-tile success"><i class="bi bi-envelope" aria-hidden="true"></i></span><div><b>We reply by e-mail</b><div class="text-secondary small">To the address you enter here.</div></div></li>
              <li class="d-flex gap-3"><span class="icon-tile violet"><i class="bi bi-person-plus" aria-hidden="true"></i></span><div><b>Ready to start now?</b><div class="text-secondary small">You can register and publish without waiting for us.</div></div></li>
            </ul>
          </div>
        </div>
      </div>
    </section>`,
})
export class ContactPage {
  private api = inject(ApiService);
  model = {name: '', email: '', organisation: '', message: ''};
  errors = signal<Record<string, string>>({});
  busy = signal(false);
  sent = signal(false);

  submit(): void {
    const errors: Record<string, string> = {};
    if (!this.model.name.trim()) {
      errors['name'] = 'Name is required';
    }
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(this.model.email.trim())) {
      errors['email'] = 'Enter a valid e-mail address';
    }
    if (!this.model.message.trim()) {
      errors['message'] = 'Message is required';
    }
    this.errors.set(errors);
    if (Object.keys(errors).length) {
      return;
    }
    this.busy.set(true);
    this.api.post('contact', this.model).subscribe({
      next: () => this.sent.set(true),
      error: e => {
        this.busy.set(false);
        this.errors.set(fieldErrors(e));
      },
    });
  }
}

@Component({
  selector: 'app-terms',
  standalone: true,
  imports: [PageHeroComponent],
  template: `
    <app-page-hero kicker="Legal" title="Terms of use" lead="These terms apply to the Orbit website, console and API."></app-page-hero>
    <section class="container py-5 prose">
      <h2>Accounts</h2>
      <p>You are responsible for keeping your sign-in details secret and for activity under your account. Administrators may deactivate accounts that misuse the platform.</p>
      <h2>Mini apps and content</h2>
      <p>Companies are responsible for the mini apps, versions and content they publish, and for having the rights to them.</p>
      <h2>Availability</h2>
      <p>We aim to keep the platform available but do not guarantee uninterrupted service. We may change or discontinue features with notice.</p>
      <h2>Contact</h2>
      <p>Questions about these terms can be sent through the Contact page.</p>
    </section>`,
})
export class TermsPage {
}

@Component({
  selector: 'app-privacy',
  standalone: true,
  imports: [PageHeroComponent],
  template: `
    <app-page-hero kicker="Legal" title="Privacy policy" lead="How Orbit handles personal information."></app-page-hero>
    <section class="container py-5 prose">
      <h2>What we collect</h2>
      <p>Account details you give us (name, e-mail, contact number, profile picture), records of the mini apps and versions you manage,
        and usage data that mini apps report (install identifiers, events, downloads and opens).</p>
      <h2>How we use it</h2>
      <p>To run the platform: signing you in, sending the notifications you or your administrators choose, and reporting usage to the companies that own the mini apps.</p>
      <h2>Your rights</h2>
      <p>You can view and correct your profile in the console, and ask us through the Contact page to access or delete your information.</p>
    </section>`,
})
export class PrivacyPage {
}
