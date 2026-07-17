import { Injectable } from '@angular/core';
import { CanActivate, ActivatedRouteSnapshot, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Injectable({ providedIn: 'root' })
export class AuthGuard implements CanActivate {

  constructor(private router: Router, private authService: AuthService) {}

  canActivate(route: ActivatedRouteSnapshot): boolean {
    const token = localStorage.getItem('accessToken');
    const role  = this.authService.getRole(); // 'ADMIN' | 'PARENT' | 'ENSEIGNANT'

    console.log('[AuthGuard] route:', route.url.toString());
    console.log('[AuthGuard] token:', !!token, '| role:', role);

    // ✅ Pas de token → login
    if (!token) {
      this.router.navigate(['/login']);
      return false;
    }

    const allowedRoles: string[] = (route.data?.['roles'] ?? [])
      .map((r: string) => this.authService.normalizeRole(r));

    console.log('[AuthGuard] allowedRoles:', allowedRoles);

    if (allowedRoles.length > 0 && !allowedRoles.includes(role ?? '')) {
      console.warn(`[AuthGuard] ❌ Role '${role}' not in ${allowedRoles}`);
      // ✅ Rediriger vers le bon dashboard, pas /login
      this.redirectToDashboard(role);
      return false;
    }

    console.log('[AuthGuard] ✅ Access granted');
    return true;
  }

  private redirectToDashboard(role: string | null): void {
    switch (role) {
      case 'ADMIN':      this.router.navigate(['/admin-dashboard']);      break;
      case 'ENSEIGNANT': this.router.navigate(['/enseignant-dashboard']); break;
      case 'PARENT':     this.router.navigate(['/parent-dashboard']);     break;
      default:           this.router.navigate(['/login']);                break;
    }
  }
}
