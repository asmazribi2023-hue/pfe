import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface RendezVousDTO {
  id: number;
  date: string;
  heure: string;
  statut: 'EN_ATTENTE' | 'CONFIRME' | 'REFUSE';
  parent?: { id: number; nom: string; prenom: string };
  enseignant?: { id: number; nom: string; prenom: string };
}

@Injectable({ providedIn: 'root' })
export class RendezVousService {
  constructor(private api: ApiService) {}

  getAll(): Observable<RendezVousDTO[]> {
    return this.api.get<RendezVousDTO[]>('/rendezvous');
  }

  create(payload: { date: string; heure: string; enseignantId: number }): Observable<RendezVousDTO> {
    return this.api.post<RendezVousDTO>('/rendezvous', payload);
  }

  updateStatus(id: number, statut: string): Observable<RendezVousDTO> {
    return this.api.patch<RendezVousDTO>(`/rendezvous/${id}/status`, { statut });
  }

  reschedule(id: number, date: string, heure: string): Observable<RendezVousDTO> {
    return this.api.patch<RendezVousDTO>(`/rendezvous/${id}/reschedule`, { date, heure });
  }

  delete(id: number): Observable<void> {
    return this.api.delete<void>(`/rendezvous/${id}`);
  }
}
