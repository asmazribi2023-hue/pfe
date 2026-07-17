import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ParentService {
  private url = `${environment.apiUrl}/parents`;

  constructor(private http: HttpClient) {}

  getAll(search?: string): Observable<any[]> {
    let params = new HttpParams();
    if (search) params = params.set('search', search);
    return this.http.get<any[]>(this.url, { params });
  }

  getById(id: number): Observable<any> {
    return this.http.get<any>(`${this.url}/${id}`);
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

  toggleStatus(id: number, active: boolean): Observable<any> {
    return this.http.patch<any>(`${this.url}/${id}/status`, { active });
  }

  affecterEleve(parentId: number, eleveId: number): Observable<any> {
    return this.http.post<any>(`${this.url}/${parentId}/affecter-eleve/${eleveId}`, {});
  }

  retirerEleve(parentId: number, eleveId: number): Observable<any> {
    return this.http.delete<any>(`${this.url}/${parentId}/eleves/${eleveId}`);
  }
}
