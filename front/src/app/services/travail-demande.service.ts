import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface TravailDemandeDTO {
  id?: number;
  titre: string;
  description?: string;
  date: string;
  classe?: { id: number; nom: string };
  matiere?: { id: number; nom: string };
  enseignant?: { id: number; nom: string; prenom: string };
}

@Injectable({
  providedIn: 'root'
})
export class TravailDemandeService {
  private apiUrl = `${environment.apiUrl}/travaux-demandes`;

  constructor(private http: HttpClient) {}

  getAll(classeId?: number, date?: string): Observable<TravailDemandeDTO[]> {
    let params = new HttpParams();
    if (classeId) {
      params = params.set('classeId', classeId.toString());
    }
    if (date) {
      params = params.set('date', date);
    }
    return this.http.get<TravailDemandeDTO[]>(this.apiUrl, { params });
  }

  getById(id: number): Observable<TravailDemandeDTO> {
    return this.http.get<TravailDemandeDTO>(`${this.apiUrl}/${id}`);
  }

  create(travail: TravailDemandeDTO): Observable<TravailDemandeDTO> {
    const formData = new URLSearchParams();
    formData.append('titre', travail.titre);
    if (travail.description) formData.append('description', travail.description);
    formData.append('date', travail.date);
    if (travail.classe?.id) formData.append('classeId', travail.classe.id.toString());
    if (travail.matiere?.id) formData.append('matiereId', travail.matiere.id.toString());
    
    return this.http.post<TravailDemandeDTO>(this.apiUrl, formData.toString(), {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
  }

  update(id: number, travail: TravailDemandeDTO): Observable<TravailDemandeDTO> {
    const formData = new URLSearchParams();
    formData.append('titre', travail.titre);
    if (travail.description) formData.append('description', travail.description);
    formData.append('date', travail.date);
    if (travail.classe?.id) formData.append('classeId', travail.classe.id.toString());
    if (travail.matiere?.id) formData.append('matiereId', travail.matiere.id.toString());
    
    return this.http.put<TravailDemandeDTO>(`${this.apiUrl}/${id}`, formData.toString(), {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
  }

  delete(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/${id}`);
  }
}
