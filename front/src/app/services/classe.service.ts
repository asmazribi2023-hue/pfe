import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ClasseService {
  private url = `${environment.apiUrl}/classes`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<any[]> {
    return this.http.get<any[]>(this.url);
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

  assignTeacher(classeId: number, enseignantId: number): Observable<any> {
    return this.http.put<any>(`${this.url}/${classeId}/enseignant`, { enseignantId });
  }

  // Retire un enseignant spécifique d'une classe
  removeTeacher(classeId: number, enseignantId: number): Observable<any> {
    return this.http.delete<any>(`${this.url}/${classeId}/enseignant/${enseignantId}`);
  }

  bulkAddStudents(classeId: number, eleveIds: number[]): Observable<any> {
    return this.http.post<any>(`${this.url}/${classeId}/eleves`, { eleveIds });
  }

  removeStudent(classeId: number, eleveId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${classeId}/eleves/${eleveId}`);
  }

  // Legacy aliases
  add(data: any): Observable<any> { return this.create(data); }
  affecterEleve(classeId: number, eleveId: number): Observable<any> {
    return this.bulkAddStudents(classeId, [eleveId]);
  }
  affecterEnseignant(classeId: number, enseignantId: number): Observable<any> {
    return this.assignTeacher(classeId, enseignantId);
  }
}
