import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

const API = `${environment.apiUrl}/users`;

@Injectable({
  providedIn: 'root'
})
export class UsersService {

  constructor(private http: HttpClient) {}
  getAllParents(): Observable<any> {
    return this.http.get(`${environment.apiUrl}/user/parents`);
  }

  addParent(parent: any): Observable<any> {
    return this.http.post(`${environment.apiUrl}/user/parents/add`, parent);
  }

  getEnfantsByParent(parentId: number): Observable<any[]> {
    return this.http.get<any[]>(`${environment.apiUrl}/parents/${parentId}/enfants`);
  }

  getEnfantsByParentAlt(parentId: number): Observable<any[]> {
    return this.http.get<any[]>(`${environment.apiUrl}/eleves/parent/${parentId}`);
  }

  updateParent(id: number, parent: any): Observable<any> {
    return this.http.put(`${environment.apiUrl}/user/parents/update/${id}`, parent);
  }

  deleteParent(id: number): Observable<any> {
    return this.http.delete(`${environment.apiUrl}/user/parents/delete/${id}`);
  }

  // ================= ENSEIGNANT =================
  getAllEnseignants(): Observable<any> {
    return this.http.get(`${environment.apiUrl}/user/enseignants`);
  }

  addEnseignant(enseignant: any): Observable<any> {
    return this.http.post(`${environment.apiUrl}/user/enseignants/add`, enseignant);
  }

  updateEnseignant(id: number, enseignant: any): Observable<any> {
    return this.http.put(`${environment.apiUrl}/user/enseignants/update/${id}`, enseignant);
  }

  deleteEnseignant(id: number): Observable<any> {
    return this.http.delete(`${environment.apiUrl}/user/enseignants/delete/${id}`);
  }
  affecterEleveAParent(parentId: number, eleveId: number): Observable<any> {
    return this.http.post(`${API}/parents/${parentId}/affecter-eleve/${eleveId}`, {});
  }

}
