import {HttpClient, HttpParams} from '@angular/common/http';
import {Injectable, inject} from '@angular/core';
import {Observable} from 'rxjs';

/** API root. In development the Angular dev server proxies it to the Spring Boot API (proxy.conf.json). */
export const API = '/orbit-api';

type Params = Record<string, string | number | boolean | null | undefined>;

/** Thin typed wrapper over HttpClient for the Orbit API. */
@Injectable({providedIn: 'root'})
export class ApiService {
  private http = inject(HttpClient);

  get<T>(path: string, params?: Params): Observable<T> {
    return this.http.get<T>(`${API}/${path}`, {params: toParams(params)});
  }

  post<T>(path: string, body: unknown = {}, params?: Params): Observable<T> {
    return this.http.post<T>(`${API}/${path}`, body, {params: toParams(params)});
  }

  put<T>(path: string, body: unknown): Observable<T> {
    return this.http.put<T>(`${API}/${path}`, body);
  }

  delete<T = void>(path: string): Observable<T> {
    return this.http.delete<T>(`${API}/${path}`);
  }

  upload<T>(path: string, file: File): Observable<T> {
    const form = new FormData();
    form.append('file', file, file.name);
    return this.http.post<T>(`${API}/${path}`, form);
  }

  /** A stored file path from the API (e.g. "files/images/x.png") as a usable URL. */
  static fileUrl(path: string | null | undefined): string | null {
    if (!path) {
      return null;
    }
    return /^https?:\/\//.test(path) ? path : `${API}/${path}`;
  }
}

function toParams(values?: Params): HttpParams {
  let params = new HttpParams();
  for (const [key, value] of Object.entries(values || {})) {
    if (value !== null && value !== undefined && value !== '') {
      params = params.set(key, String(value));
    }
  }
  return params;
}
