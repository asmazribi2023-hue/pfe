import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ContactRequest {
  nom: string;
  email: string;
  sujet: string;
  message: string;
}

@Injectable({ providedIn: 'root' })
export class ContactService {
  private url = `${environment.apiUrl}/auth/contact`;

  constructor(private http: HttpClient) {}

  send(data: ContactRequest): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(this.url, data);
  }
}
