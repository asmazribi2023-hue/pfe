import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface FactureDTO {
  id?: number;
  numeroFacture?: string;
  type: string;
  libelle: string;
  montant: number;
  statut: string;
  dateEmission?: string;
  dateEcheance?: string;
  datePaiement?: string;
  moisConcerne?: string;
  anneeScolaire?: string;
  recurrent: boolean;
  eleve?: {
    id: number;
    nom: string;
    prenom: string;
  };
  parent?: {
    id: number;
    nom: string;
    prenom: string;
    email: string;
  };
  transaction?: {
    id: number;
    numeroTransaction: string;
    statut: string;
  };
  notes?: string;
}

export interface CreateFactureRequest {
  type: string;
  libelle: string;
  montant: number;
  dateEcheance: string;
  moisConcerne?: string;
  anneeScolaire: string;
  recurrent: boolean;
  eleveId: number;
  parentId: number;
  notes?: string;
}

@Injectable({
  providedIn: 'root'
})
export class FactureService {
  private apiUrl = `${environment.apiUrl}/factures`;

  constructor(private http: HttpClient) {}

  getAllFactures(): Observable<FactureDTO[]> {
    return this.http.get<FactureDTO[]>(this.apiUrl);
  }

  getFactureById(id: number): Observable<FactureDTO> {
    return this.http.get<FactureDTO>(`${this.apiUrl}/${id}`);
  }

  getFacturesByParent(parentId: number): Observable<FactureDTO[]> {
    return this.http.get<FactureDTO[]>(`${this.apiUrl}/parent/${parentId}`);
  }

  getFacturesEnAttente(parentId: number): Observable<FactureDTO[]> {
    return this.http.get<FactureDTO[]>(`${this.apiUrl}/parent/${parentId}/en-attente`);
  }

  getFacturesByEleve(eleveId: number): Observable<FactureDTO[]> {
    return this.http.get<FactureDTO[]>(`${this.apiUrl}/eleve/${eleveId}`);
  }

  createFacture(request: CreateFactureRequest): Observable<FactureDTO> {
    return this.http.post<FactureDTO>(this.apiUrl, request);
  }

  annulerFacture(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  verifierFacturesExpirees(): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/verifier-expirations`, {});
  }
}
