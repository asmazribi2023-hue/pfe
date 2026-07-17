import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class DevoirService {
  private url = `${environment.apiUrl}/devoirs`;

  constructor(private http: HttpClient) {}


  getAll(classeId?: number, matiereId?: number): Observable<any[]> {
    let params = new HttpParams();
    if (classeId)  params = params.set('classeId',  classeId.toString());
    if (matiereId) params = params.set('matiereId', matiereId.toString());
    return this.http.get<any[]>(this.url, { params });
  }

  getById(id: number): Observable<any> {
    return this.http.get<any>(`${this.url}/${id}`);
  }

  create(formData: FormData): Observable<any> {
    return this.http.post<any>(this.url, formData);
  }

  update(id: number, formData: FormData): Observable<any> {
    return this.http.put<any>(`${this.url}/${id}`, formData);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  downloadDevoirFile(devoirId: number): Observable<Blob> {
    return this.http.get(
      `${this.url}/${devoirId}/download`,
      { responseType: 'blob' }
    );
  }

  /**
   * Déclenche le téléchargement navigateur d'un Blob avec le nom de fichier donné.
   * Appeler cette méthode dans le composant après avoir reçu le Blob.
   */
  triggerBrowserDownload(blob: Blob, fileName: string): void {
    const objectUrl = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = objectUrl;
    a.download = fileName;
    a.style.display = 'none';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(objectUrl);
  }

  // ─── MÉTHODES UTILITAIRES (conservées pour compatibilité) ────────────────────

  /**
   * @deprecated Préférer downloadDevoirFile() qui passe par l'endpoint sécurisé.
   * Cette méthode peut échouer si le fichier n'est pas servi statiquement
   * ou si l'URL nécessite un JWT.
   */
  downloadFromUrl(fichierUrl: string): Observable<Blob> {
    const fullUrl = this.getFileUrl(fichierUrl);
    return this.http.get(fullUrl, { responseType: 'blob' });
  }

  getFileUrl(fichierUrl: string): string {
    if (!fichierUrl) return '';
    if (fichierUrl.startsWith('http://') || fichierUrl.startsWith('https://')) {
      return fichierUrl;
    }
    const clean = fichierUrl.replace(/^\/+/, '');
    return `${environment.fileBaseUrl}/${clean}`;
  }

  saveFile(fichierUrl: string, _fileName: string): Observable<Blob> {
    return this.downloadFromUrl(fichierUrl);
  }
}
