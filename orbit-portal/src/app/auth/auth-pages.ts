import {Component, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';

import {ApiService} from '../core/api.service';
import {AuthService} from '../core/auth.service';
import {fieldErrors} from '../core/http.interceptor';
import {ToastService} from '../core/toast.service';

const PASSWORD_RULE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,100}$/;
const PASSWORD_HINT = 'At least 8 characters with an upper-case letter, a lower-case letter and a number.';

/** Shared split-screen frame for the account screens: brand panel (desktop) + form panel. */
const FRAME_START = `
  <div class="auth-split">
    <aside class="auth-aside">
      <a routerLink="/" class="app-brand fs-4 text-white"><span class="mark"><i class="bi bi-globe2" aria-hidden="true"></i></span>Orbit</a>
      <div>
        <h2>One super app.<br>Endless mini apps.</h2>
        <p class="text-muted-light mb-4">Build, publish and measure the services your users need, from one console.</p>
        <div class="point"><span class="icon-tile"><i class="bi bi-rocket-takeoff" aria-hidden="true"></i></span><div><b>Ship independently</b><div class="text-muted-light small">Publish mini app versions without an app store release.</div></div></div>
        <div class="point"><span class="icon-tile"><i class="bi bi-shield-lock" aria-hidden="true"></i></span><div><b>One secure login</b><div class="text-muted-light small">Every service shares the super app's sign-in.</div></div></div>
        <div class="point"><span class="icon-tile"><i class="bi bi-graph-up-arrow" aria-hidden="true"></i></span><div><b>Built-in analytics</b><div class="text-muted-light small">Usage, funnels and retention for every mini app.</div></div></div>
      </div>
      <small class="text-muted-light">© Orbit · <a class="text-white" routerLink="/privacy-policy">Privacy</a> · <a class="text-white" routerLink="/terms-of-use">Terms</a></small>
    </aside>
    <main class="auth-panel">
      <div class="auth-card">
        <div>
          <a routerLink="/" class="app-brand fs-5 d-lg-none"><span class="mark"><i class="bi bi-globe2" aria-hidden="true"></i></span>Orbit</a>`;
const FRAME_END = `
      </div>
    </main>
  </div>`;

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: FRAME_START + `
        <h1 class="mt-4 mb-1">Welcome back</h1>
        <p class="text-secondary mb-0">Sign in to the Orbit console.</p>
      </div>
      <form class="mt-4" (ngSubmit)="submit()" novalidate>
        <div class="mb-3">
          <label class="form-label" for="username">Username (e-mail)</label>
          <input class="form-control" id="username" name="username" type="email" autocomplete="username" required [(ngModel)]="username">
        </div>
        <div class="mb-3">
          <label class="form-label" for="password">Password</label>
          <input class="form-control" id="password" name="password" type="password" autocomplete="current-password" required [(ngModel)]="password">
        </div>
        <button class="btn btn-primary w-100" type="submit" [disabled]="busy() || !username || !password">
          @if (busy()) { <span class="spinner-border spinner-border-sm me-1"></span> } Sign in
        </button>
        <div class="text-center small mt-3">
          <a routerLink="/reset-login">Forgot username?</a> · <a routerLink="/register">Create an account</a>
        </div>
      </form>` + FRAME_END,
})
export class LoginPage {
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  username = '';
  password = '';
  busy = signal(false);

  submit(): void {
    this.busy.set(true);
    this.auth.login(this.username.trim(), this.password).subscribe({
      next: () => this.router.navigateByUrl(this.route.snapshot.queryParamMap.get('returnUrl') || '/dashboard'),
      error: () => this.busy.set(false),
    });
  }
}

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: FRAME_START + `
        <h1 class="mt-4 mb-1">Create your account</h1>
        <p class="text-secondary mb-0">Register as a developer to build and publish mini apps.</p>
      </div>
      <form class="mt-4" (ngSubmit)="submit()" novalidate>
        <div class="row g-3">
          @for (f of fields; track f.key) {
            <div [class]="f.half ? 'col-sm-6' : 'col-12'">
              <label class="form-label" [for]="f.key">{{ f.label }} <span class="text-danger">*</span></label>
              <input class="form-control" [id]="f.key" [name]="f.key" [type]="f.type" [attr.autocomplete]="f.autocomplete" required
                     [class.is-invalid]="errors()[f.key]" [(ngModel)]="model[f.key]" (ngModelChange)="clear(f.key)">
              @if (errors()[f.key]) { <div class="invalid-feedback">{{ errors()[f.key] }}</div> }
              @else if (f.key === 'password') { <div class="form-text">${PASSWORD_HINT}</div> }
            </div>
          }
        </div>
        <button class="btn btn-primary w-100 mt-4" type="submit" [disabled]="busy()">
          @if (busy()) { <span class="spinner-border spinner-border-sm me-1"></span> } Register
        </button>
        <div class="text-center small mt-3">
          <a routerLink="/reset-login">Forgot username?</a> · <a routerLink="/login">Already have an account?</a>
        </div>
      </form>` + FRAME_END,
})
export class RegisterPage {
  private api = inject(ApiService);
  private router = inject(Router);
  private toasts = inject(ToastService);

  fields = [
    {key: 'firstName', label: 'First name', type: 'text', autocomplete: 'given-name', half: true},
    {key: 'lastName', label: 'Surname', type: 'text', autocomplete: 'family-name', half: true},
    {key: 'email', label: 'Email', type: 'email', autocomplete: 'email', half: false},
    {key: 'contactNumber', label: 'Contact number', type: 'tel', autocomplete: 'tel', half: false},
    {key: 'password', label: 'Password', type: 'password', autocomplete: 'new-password', half: false},
    {key: 'passwordCheck', label: 'Confirm password', type: 'password', autocomplete: 'new-password', half: false},
  ];
  model: Record<string, string> = {firstName: '', lastName: '', email: '', contactNumber: '', password: '', passwordCheck: ''};
  errors = signal<Record<string, string>>({});
  busy = signal(false);

  clear(key: string): void {
    if (this.errors()[key]) {
      this.errors.update(e => ({...e, [key]: ''}));
    }
  }

  submit(): void {
    const errors: Record<string, string> = {};
    for (const f of this.fields) {
      if (!this.model[f.key].trim()) {
        errors[f.key] = `${f.label} is required`;
      }
    }
    if (!errors['email'] && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(this.model['email'].trim())) {
      errors['email'] = 'Enter a valid e-mail address';
    }
    if (!errors['password'] && !PASSWORD_RULE.test(this.model['password'])) {
      errors['password'] = PASSWORD_HINT;
    }
    if (!errors['passwordCheck'] && this.model['password'] !== this.model['passwordCheck']) {
      errors['passwordCheck'] = 'Please confirm the password';
    }
    this.errors.set(errors);
    if (Object.keys(errors).length) {
      return;
    }
    this.busy.set(true);
    this.api.post('users/register', this.model).subscribe({
      next: () => {
        this.toasts.success('You have successfully registered', 'Sign in with your e-mail and password.');
        this.router.navigateByUrl('/login');
      },
      error: e => {
        this.busy.set(false);
        this.errors.set(fieldErrors(e));
      },
    });
  }
}

@Component({
  selector: 'app-reset-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: FRAME_START + `
        <h1 class="mt-4 mb-1">Forgot your username?</h1>
        <p class="text-secondary mb-0">We will e-mail your username and a link to set a new password.</p>
      </div>
      <div class="mt-4">
        @if (sent()) {
          <div class="text-center">
            <i class="bi bi-envelope-check fs-1 text-success"></i>
            <h2 class="h5 mt-2">Check your e-mail</h2>
            <p class="text-secondary">If an account exists for <b>{{ username }}</b>, we sent your username and a link to set a new password.</p>
            <a class="btn btn-outline-primary" routerLink="/login">Back to sign in</a>
          </div>
        } @else {
          <form (ngSubmit)="submit()" novalidate>
            <p class="text-secondary small">Enter the e-mail address you registered with. We'll e-mail your username and a link to set a new password.</p>
            <div class="mb-3">
              <label class="form-label" for="username">Email</label>
              <input class="form-control" id="username" name="username" type="email" autocomplete="email" required [(ngModel)]="username">
            </div>
            <button class="btn btn-primary w-100" type="submit" [disabled]="busy() || !username.trim()">
              @if (busy()) { <span class="spinner-border spinner-border-sm me-1"></span> } Send reset link
            </button>
            <div class="text-center small mt-3"><a routerLink="/login">Already have an account?</a></div>
          </form>
        }
      </div>` + FRAME_END,
})
export class ResetLoginPage {
  private api = inject(ApiService);
  username = '';
  busy = signal(false);
  sent = signal(false);

  submit(): void {
    this.busy.set(true);
    this.api.post('users/reset-login', {username: this.username.trim()}).subscribe({
      next: () => this.sent.set(true),
      error: () => this.busy.set(false),
    });
  }
}

@Component({
  selector: 'app-update-password',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: FRAME_START + `
        <h1 class="mt-4 mb-1">Set a new password</h1>
        <p class="text-secondary mb-0">Choose a strong password you have not used before.</p>
      </div>
      <form class="mt-4" (ngSubmit)="submit()" novalidate>
        <div class="mb-3">
          <label class="form-label" for="password">New password</label>
          <input class="form-control" id="password" name="password" type="password" autocomplete="new-password" [class.is-invalid]="error()" [(ngModel)]="password">
          <div class="form-text">${PASSWORD_HINT}</div>
        </div>
        <div class="mb-3">
          <label class="form-label" for="passwordCheck">Confirm password</label>
          <input class="form-control" id="passwordCheck" name="passwordCheck" type="password" autocomplete="new-password" [class.is-invalid]="error()" [(ngModel)]="passwordCheck">
          @if (error()) { <div class="invalid-feedback">{{ error() }}</div> }
        </div>
        <button class="btn btn-primary w-100" type="submit" [disabled]="busy()">
          @if (busy()) { <span class="spinner-border spinner-border-sm me-1"></span> } Update password
        </button>
        <div class="text-center small mt-3"><a routerLink="/reset-login">Request a new link</a></div>
      </form>` + FRAME_END,
})
export class UpdatePasswordPage {
  private api = inject(ApiService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private toasts = inject(ToastService);
  password = '';
  passwordCheck = '';
  error = signal('');
  busy = signal(false);

  submit(): void {
    if (!PASSWORD_RULE.test(this.password)) {
      this.error.set(PASSWORD_HINT);
      return;
    }
    if (this.password !== this.passwordCheck) {
      this.error.set('Please confirm the password');
      return;
    }
    this.error.set('');
    this.busy.set(true);
    const otp = this.route.snapshot.paramMap.get('otp');
    this.api.post(`users/update-password/${otp}`, {password: this.password, passwordCheck: this.passwordCheck}).subscribe({
      next: () => {
        this.toasts.success('Password updated', 'Sign in with your new password.');
        this.router.navigateByUrl('/login');
      },
      error: () => this.busy.set(false),
    });
  }
}
