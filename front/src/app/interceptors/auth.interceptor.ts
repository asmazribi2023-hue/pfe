import { Injectable } from '@angular/core';
import {
  HttpRequest, HttpHandler, HttpEvent, HttpInterceptor, HttpErrorResponse
} from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Router } from '@angular/router';

@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  constructor(private router: Router) {
    console.log('[AuthInterceptor] Interceptor instance created');
  }

  intercept(request: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {
    const token = localStorage.getItem('accessToken');

    console.log('[AuthInterceptor] Request URL:', request.url);
    console.log('[AuthInterceptor] Token from localStorage:', token ? token.substring(0, 20) + '...' : 'NULL');

    if (token) {
      request = request.clone({
        headers: request.headers.set('Authorization', 'Bearer ' + token)
      });
      console.log('[AuthInterceptor] Authorization header added');
    } else {
      console.log('[AuthInterceptor] ⚠️ No token found, request sent without Authorization header');
    }

    return next.handle(request).pipe(
      catchError((error: HttpErrorResponse) => {
        console.log('[AuthInterceptor] Error:', error.status, error.message);
        if (error.status === 401) {
          localStorage.clear();
          this.router.navigate(['/login']);
        }
        return throwError(() => error);
      })
    );
  }
}
