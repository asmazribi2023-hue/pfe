import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class EleveService {
  private url = `${environment.apiUrl}/eleves`;

  constructor(private http: HttpClient) {}

  getAllEleves(search?: string, classeId?: number, parentId?: number): Observable<any[]> {
    let params = new HttpParams();
    if (search) params = params.set('search', search);
    if (classeId) params = params.set('classeId', classeId.toString());
    if (parentId) params = params.set('parentId', parentId.toString());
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

  changeClasse(id: number, classeId: number): Observable<any> {
    return this.http.put<any>(`${this.url}/${id}/classe`, { classeId });
  }

  linkParents(id: number, parentIds: number[]): Observable<any> {
    return this.http.post<any>(`${this.url}/${id}/parents`, { parentIds });
  }

  importEleves(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<any>(`${this.url}/import`, formData);
  }

  // Legacy aliases used by other components
  ajouterEleve(eleve: any): Observable<any> { return this.create(eleve); }
  modifierEleve(id: number, eleve: any): Observable<any> { return this.update(id, eleve); }
  supprimerEleve(id: number): Observable<void> { return this.delete(id); }
}
