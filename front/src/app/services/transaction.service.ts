import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface TransactionDTO {
  id?: number;
  numeroTransaction?: string;
  factureId?: number;
  numeroFacture?: string;
  montant: number;
  statut: string;
  methodePaiement: string;
  dateTransaction?: string;
  dernierQuatreChiffres?: string;
  nomTitulaire?: string;
  referencePaiement?: string;
  codeAutorisation?: string;
  messageErreur?: string;
  parent?: {
    id: number;
    nom: string;
    prenom: string;
    email: string;
  };
}

@Injectable({
  providedIn: 'root'
})
export class TransactionService {
  private apiUrl = `${environment.apiUrl}/transactions`;

  constructor(private http: HttpClient) {}

  getAllTransactions(): Observable<TransactionDTO[]> {
    return this.http.get<TransactionDTO[]>(this.apiUrl);
  }

  getTransactionById(id: number): Observable<TransactionDTO> {
    return this.http.get<TransactionDTO>(`${this.apiUrl}/${id}`);
  }

  getTransactionsByParent(parentId: number): Observable<TransactionDTO[]> {
    return this.http.get<TransactionDTO[]>(`${this.apiUrl}/parent/${parentId}`);
  }

  getTransactionByFacture(factureId: number): Observable<TransactionDTO> {
    return this.http.get<TransactionDTO>(`${this.apiUrl}/facture/${factureId}`);
  }
}
