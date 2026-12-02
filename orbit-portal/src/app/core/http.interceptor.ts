import {HttpErrorResponse, HttpInterceptorFn} from '@angular/common/http';
import {inject} from '@angular/core';
import {catchError, throwError} from 'rxjs';

import {API} from './api.service';
import {AuthService} from './auth.service';
import {ApiError} from './models';
import {ToastService} from './toast.service';

/**
 * Adds the bearer token to API calls. A 401 on a signed-in call ends the session; other failures raise one toast
 * (form validation errors with field messages are left to the form).
 */
export const apiInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const toasts = inject(ToastService);
  const token = req.url.startsWith(API) ? auth.token() : null;
  const request = token ? req.clone({setHeaders: {Authorization: `Bearer ${token}`}}) : req;
  return next(request).pipe(catchError((error: HttpErrorResponse) => {
    const body = error.error as ApiError | null;
    if (error.status === 401 && token) {
      toasts.info('Your session has ended', 'Please sign in again.');
      auth.logout();
    } else if (!(error.status === 400 && body?.fields)) {
      toasts.error(error.status === 0 ? 'Cannot reach the server' : 'Request failed',
        error.status === 0 ? 'Check that the API is running.' : body?.message || error.message);
    }
    return throwError(() => error);
  }));
};

/** Field messages from a 400 response, for showing under form inputs. */
export function fieldErrors(error: unknown): Record<string, string> {
  return error instanceof HttpErrorResponse ? (error.error as ApiError | null)?.fields || {} : {};
}
