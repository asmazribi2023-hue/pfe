import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ProfileData {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  telephone: string;
  role: string;
  photoUrl: string;
}

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private base = `${environment.apiUrl}/auth`;

  constructor(private http: HttpClient) {}

  getMe(): Observable<ProfileData> {
    return this.http.get<ProfileData>(`${this.base}/me`);
  }

  updateMe(data: Partial<ProfileData>): Observable<ProfileData> {
    return this.http.put<ProfileData>(`${this.base}/me`, data);
  }

  uploadPhoto(file: File): Observable<{ photoUrl: string }> {
    const fd = new FormData();
    fd.append('photo', file);
    return this.http.post<{ photoUrl: string }>(`${this.base}/me/photo`, fd);
  }

  getPhotoFullUrl(photoUrl: string): string {
    if (!photoUrl) return '';
    if (photoUrl.startsWith('http')) return photoUrl;
    return `${environment.fileBaseUrl}/${photoUrl.replace(/^\/+/, '')}`;
  }
}
