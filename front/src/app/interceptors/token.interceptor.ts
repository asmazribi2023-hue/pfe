import { Injectable } from '@angular/core';
import {
  HttpRequest,
  HttpHandler,
  HttpEvent,
  HttpInterceptor,
  HttpErrorResponse
} from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Router } from '@angular/router';

@Injectable()
export class TokenInterceptor implements HttpInterceptor {

  constructor(private router: Router) {}

  intercept(request: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {

    // ✅ Routes publiques — pas de token
    if (this.isPublicRoute(request.url)) {
      return next.handle(request);
    }

    const token = localStorage.getItem('accessToken');

    if (token) {
      const cloned = request.clone({
        setHeaders: { Authorization: `Bearer ${token}` }
      });

      return next.handle(cloned).pipe(
        catchError((error: HttpErrorResponse) => {
          console.log('❌ HTTP Error:', error.status, request.url);

          if (error.status === 401) {
            // ✅ /auth/me est un appel optionnel de refresh de profil
            // Un 401 dessus ne doit PAS détruire la session
            if (request.url.includes('/auth/me')) {
              console.warn('[Interceptor] 401 on /auth/me — session kept');
              return throwError(() => error);
            }

            // Tous les autres 401 = token vraiment invalide
            console.log('[Interceptor] 401 → clearing session');
            localStorage.clear();
            this.router.navigate(['/login']);
          }

          return throwError(() => error);
        })
      );
    }

    // ✅ Pas de token — laisser passer sans Authorization
    // Le guard AuthGuard gère la redirection si nécessaire
    return next.handle(request).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status === 401) {
          this.router.navigate(['/login']);
        }
        return throwError(() => error);
      })
    );
  }

  private isPublicRoute(url: string): boolean {
    return [
      '/auth/login',
      '/auth/forgot-password',
      '/auth/reset-password',
      '/auth/contact'
    ].some(route => url.includes(route));
  }
}
