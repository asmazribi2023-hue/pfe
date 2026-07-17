import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface MessageUser {
  id: number;
  nom: string;
  prenom: string;
  role: string;
}

export interface MessageDTO {
  id: number;
  contenu: string;
  date: string;
  read?: boolean;
  isRead?: boolean;
  expediteur?: MessageUser;
  destinataire?: MessageUser;
}

@Injectable({ providedIn: 'root' })
export class MessageService {
  constructor(private api: ApiService) {}

  getInbox(): Observable<MessageDTO[]> {
    return this.api.get<MessageDTO[]>('/messages/inbox');
  }

  getSent(): Observable<MessageDTO[]> {
    return this.api.get<MessageDTO[]>('/messages/sent');
  }

  getThread(otherUserId: number): Observable<MessageDTO[]> {
    return this.api.get<MessageDTO[]>(`/messages/thread/${otherUserId}`);
  }

  send(destinataireId: number, contenu: string): Observable<MessageDTO> {
    return this.api.post<MessageDTO>('/messages', { destinataireId, contenu });
  }

  broadcast(classeId: number, contenu: string): Observable<{ sentCount: number }> {
    return this.api.post<{ sentCount: number }>('/messages/broadcast', { classeId, contenu });
  }

  markRead(id: number): Observable<MessageDTO> {
    return this.api.patch<MessageDTO>(`/messages/${id}/read`, {});
  }

  delete(id: number): Observable<void> {
    return this.api.delete<void>(`/messages/${id}`);
  }

  deleteConversation(userId: number): Observable<void> {
    return this.api.delete<void>(`/messages/conversation/${userId}`);
  }
}
