import {Injectable, computed, inject, signal} from '@angular/core';
import {Router} from '@angular/router';
import {Observable, tap} from 'rxjs';

import {ApiService} from './api.service';
import {LoginResponse, User} from './models';

const STORAGE_KEY = 'orbit.session';

interface Session {
  token: string;
  expiresAt: number;
  user: User;
}

/** The signed-in session (token + user), kept in localStorage so a refresh stays signed in until the token expires. */
@Injectable({providedIn: 'root'})
export class AuthService {
  private api = inject(ApiService);
  private router = inject(Router);
  private session = signal<Session | null>(this.restore());

  readonly user = computed(() => this.session()?.user ?? null);
  readonly isSignedIn = computed(() => !!this.session());
  readonly isAdmin = computed(() => this.session()?.user.role === 'ADMIN');

  token(): string | null {
    const s = this.session();
    if (s && Date.now() >= s.expiresAt) {
      this.clear();
      return null;
    }
    return s?.token ?? null;
  }

  login(username: string, password: string): Observable<LoginResponse> {
    return this.api.post<LoginResponse>('users/login', {username, password}).pipe(tap(r => this.useLogin(r)));
  }

  /** Stores a token + user from the API (login, or a call that re-issues the token such as creating your company). */
  useLogin(r: LoginResponse): void {
    this.save({token: r.token, expiresAt: Date.now() + r.expiresIn * 1000, user: r.user});
  }

  /** Updates the stored user after a profile edit. */
  updateUser(user: User): void {
    const s = this.session();
    if (s) {
      this.save({...s, user});
    }
  }

  logout(): void {
    this.clear();
    this.router.navigateByUrl('/login');
  }

  clear(): void {
    this.session.set(null);
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      // Storage unavailable: nothing to clear.
    }
  }

  private save(s: Session): void {
    this.session.set(s);
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(s));
    } catch {
      // Storage unavailable: the session lasts for this page only.
    }
  }

  private restore(): Session | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const s = raw ? (JSON.parse(raw) as Session) : null;
      return s && s.expiresAt > Date.now() ? s : null;
    } catch {
      return null;
    }
  }
}
