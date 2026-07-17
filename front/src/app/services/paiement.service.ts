import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { TransactionDTO } from './transaction.service';

export interface PaiementRequest {
  factureId: number;
  methodePaiement: string;
  numeroCarte?: string;
  nomTitulaire?: string;
  dateExpiration?: string;
  cvv?: string;
}

@Injectable({
  providedIn: 'root'
})
export class PaiementService {
  private apiUrl = `${environment.apiUrl}/paiements`;

  constructor(private http: HttpClient) {}

  effectuerPaiement(request: PaiementRequest): Observable<TransactionDTO> {
    return this.http.post<TransactionDTO>(`${this.apiUrl}/effectuer`, request);
  }
}
