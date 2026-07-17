import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ContactMessage {
  id: number;
  nom: string;
  email: string;
  sujet: string;
  message: string;
  dateEnvoi: string;
  lu: boolean;
}

@Injectable({ providedIn: 'root' })
export class ContactMessageService {
  private url = `${environment.apiUrl}/contact-messages`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<ContactMessage[]> {
    return this.http.get<ContactMessage[]>(this.url);
  }

  getUnreadCount(): Observable<{ count: number }> {
    return this.http.get<{ count: number }>(`${this.url}/unread-count`);
  }

  markRead(id: number): Observable<ContactMessage> {
    return this.http.patch<ContactMessage>(`${this.url}/${id}/read`, {});
  }

  markAllRead(): Observable<any> {
    return this.http.patch(`${this.url}/read-all`, {});
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
