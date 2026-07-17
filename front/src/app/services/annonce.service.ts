import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface AnnonceDTO {
  id: number;
  titre: string;
  contenu: string;
  date: string;
  audience: 'ENSEIGNANT' | 'PARENT';
  classe?: { id: number; nom: string };
  auteur?: { id: number; nom: string; prenom: string; role: string };
}

@Injectable({ providedIn: 'root' })
export class AnnonceService {
  constructor(private api: ApiService) {}

  getAll(): Observable<AnnonceDTO[]> {
    return this.api.get<AnnonceDTO[]>('/annonces');
  }

  create(payload: { titre: string; contenu: string; audience: string; classeId?: number | null }): Observable<AnnonceDTO> {
    return this.api.post<AnnonceDTO>('/annonces', payload);
  }

  update(id: number, payload: { titre: string; contenu: string; audience: string; classeId?: number | null }): Observable<AnnonceDTO> {
    return this.api.put<AnnonceDTO>(`/annonces/${id}`, payload);
  }

  delete(id: number): Observable<void> {
    return this.api.delete<void>(`/annonces/${id}`);
  }
}
