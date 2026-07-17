import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ConfigurationTarifDTO {
  id?: number;
  type: string;
  montantDefaut: number;
  description?: string;
  actif: boolean;
  anneeScolaire?: string;
}

@Injectable({
  providedIn: 'root'
})
export class ConfigurationTarifService {
  private apiUrl = `${environment.apiUrl}/tarifs`;

  constructor(private http: HttpClient) {}

  getAllConfigurations(): Observable<ConfigurationTarifDTO[]> {
    return this.http.get<ConfigurationTarifDTO[]>(this.apiUrl);
  }

  getConfigurationsActives(): Observable<ConfigurationTarifDTO[]> {
    return this.http.get<ConfigurationTarifDTO[]>(`${this.apiUrl}/actifs`);
  }

  getConfigurationByType(type: string): Observable<ConfigurationTarifDTO> {
    return this.http.get<ConfigurationTarifDTO>(`${this.apiUrl}/type/${type}`);
  }

  createOrUpdateConfiguration(config: ConfigurationTarifDTO): Observable<ConfigurationTarifDTO> {
    return this.http.post<ConfigurationTarifDTO>(this.apiUrl, config);
  }

  deleteConfiguration(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
