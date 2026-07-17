import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private baseUrl = `${environment.apiUrl}/auth`;

  constructor(private http: HttpClient) {}

  login(credentials: { email: string; motDePasse: string }): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/login`, credentials);
  }

  forgotPassword(email: string): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/forgot-password`, { email });
  }

  resetPassword(token: string, newPassword: string): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/reset-password`, { token, newPassword });
  }

  changePassword(oldPassword: string, newPassword: string): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/change-password`, { oldPassword, newPassword });
  }

  updateProfile(data: { nom: string; prenom: string; telephone?: string }): Observable<any> {
    return this.http.put<any>(`${this.baseUrl}/me`, data);
  }

  getMe(): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/me`);
  }

  storeSession(response: any): void {
    const token = response?.token || '';
    if (!token) {
      console.error('[AuthService] ❌ No token in response!', response);
      return;
    }

    localStorage.setItem('accessToken', token);
    localStorage.setItem('role', this.normalizeRole(response?.role));

    const userId = response?.userId ?? response?.id ?? response?.user_id ?? null;
    if (userId !== null && userId !== undefined && Number(userId) > 0) {
      localStorage.setItem('userId', String(userId));
    }

    if (response?.nom)        localStorage.setItem('nom',        response.nom);
    if (response?.prenom)     localStorage.setItem('prenom',     response.prenom);
    if (response?.email)      localStorage.setItem('email',      response.email);      // ✅ ajout
    if (response?.telephone)  localStorage.setItem('telephone',  response.telephone);  // ✅ ajout
    if (response?.photoUrl)   localStorage.setItem('photoUrl',   response.photoUrl);
    if (response?.specialite) localStorage.setItem('specialite', response.specialite);

    console.log('[AuthService] ✅ Session stored:', {
      token: token.substring(0, 20) + '...',
      role: localStorage.getItem('role'),
      userId: localStorage.getItem('userId'),
      nom: localStorage.getItem('nom'),
      prenom: localStorage.getItem('prenom'),
    });
  }

  logout(): void {
    localStorage.clear();
  }

  getRole(): string | null {
    const role = localStorage.getItem('role');
    return role ? this.normalizeRole(role) : null;
  }

  getUserId(): number {
    const stored = Number(localStorage.getItem('userId'));
    if (stored > 0) return stored;
    return this.getUserIdFromToken();
  }

  private getUserIdFromToken(): number {
    try {
      const token = localStorage.getItem('accessToken');
      if (!token) return 0;
      const payload = JSON.parse(atob(token.split('.')[1]));
      const id = payload?.userId ?? payload?.id ?? payload?.sub_id ?? payload?.user_id ?? 0;
      const numId = Number(id);
      if (numId > 0) localStorage.setItem('userId', String(numId));
      return numId;
    } catch {
      return 0;
    }
  }

  isAdmin():      boolean { return this.getRole() === 'ADMIN'; }
  isEnseignant(): boolean { return this.getRole() === 'ENSEIGNANT'; }
  isParent():     boolean { return this.getRole() === 'PARENT'; }
  isLoggedIn():   boolean { return !!localStorage.getItem('accessToken'); }

  normalizeRole(role: string | null | undefined): string {
    const normalized = (role || '').trim().toUpperCase();
    return normalized.startsWith('ROLE_') ? normalized.substring(5) : normalized;
  }
}
