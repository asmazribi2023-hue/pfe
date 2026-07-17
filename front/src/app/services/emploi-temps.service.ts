import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class EmploiTempsService {
  private url = `${environment.apiUrl}/emploi-du-temps`;

  constructor(private http: HttpClient) {}

  getByClasse(classeId: number): Observable<any[]> {
    return this.http.get<any[]>(this.url, { params: new HttpParams().set('classeId', classeId.toString()) });
  }

  getPlanning(classeId: number): Observable<any[]> {
    return this.getByClasse(classeId);
  }

  getByEnseignant(enseignantId: number): Observable<any[]> {
    return this.http.get<any[]>(this.url, { params: new HttpParams().set('enseignantId', enseignantId.toString()) });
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
}
