import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';

import {AuthService} from './auth.service';

/** Console pages: signed-in users only (else /login, then back). */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  return auth.token() ? true : inject(Router).createUrlTree(['/login'], {queryParams: {returnUrl: state.url}});
};

/** Administrator-only pages. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAdmin() ? true : inject(Router).createUrlTree(['/dashboard']);
};

/** Login / register: signed-in users go straight to the console. */
export const guestGuard: CanActivateFn = () => {
  return inject(AuthService).token() ? inject(Router).createUrlTree(['/dashboard']) : true;
};
