import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class NoteService {
  private url = `${environment.apiUrl}/notes`;

  constructor(private http: HttpClient) {}

  getAll(classeId?: number, matiereId?: number, eleveId?: number): Observable<any[]> {
    let params = new HttpParams();
    if (classeId) params = params.set('classeId', classeId.toString());
    if (matiereId) params = params.set('matiereId', matiereId.toString());
    if (eleveId) params = params.set('eleveId', eleveId.toString());
    return this.http.get<any[]>(this.url, { params });
  }

  getByEleve(eleveId: number): Observable<any[]> {
    return this.getAll(undefined, undefined, eleveId);
  }

  create(data: any): Observable<any> {
    return this.http.post<any>(this.url, data);
  }

  update(id: number, data: any): Observable<any> {
    return this.http.put<any>(`${this.url}/${id}`, data);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  getMoyenne(eleveId: number): Observable<any> {
    return this.http.get<any>(`${this.url}/moyenne/${eleveId}`);
  }

  getBulletin(eleveId: number): Observable<Blob> {
    return this.http.get(`${this.url}/bulletin/${eleveId}`, { responseType: 'blob' });
  }
}
