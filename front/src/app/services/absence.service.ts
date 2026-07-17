import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AbsenceService {
  private url = `${environment.apiUrl}/absences`;

  constructor(private http: HttpClient) {}

  bulkUpsert(classeId: number, date: string, seance: string, absents: any[]): Observable<any[]> {
    return this.http.post<any[]>(this.url, { classeId, date, seance, absents });
  }

  getAll(eleveId?: number, classeId?: number, dateDebut?: string, dateFin?: string): Observable<any[]> {
    let params = new HttpParams();
    if (eleveId) params = params.set('eleveId', eleveId.toString());
    if (classeId) params = params.set('classeId', classeId.toString());
    if (dateDebut) params = params.set('dateDebut', dateDebut);
    if (dateFin) params = params.set('dateFin', dateFin);
    return this.http.get<any[]>(this.url, { params });
  }

  getByEleve(eleveId: number): Observable<any[]> {
    return this.getAll(eleveId);
  }

  getExisting(classeId: number, date: string, seance: string): Observable<any[]> {
    const params = new HttpParams()
      .set('classeId', classeId.toString())
      .set('date', date)
      .set('seance', seance);
    return this.http.get<any[]>(`${this.url}/existing`, { params });
  }

  update(id: number, motif: string, seance: string): Observable<any> {
    return this.http.put<any>(`${this.url}/${id}`, { motif, seance });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
