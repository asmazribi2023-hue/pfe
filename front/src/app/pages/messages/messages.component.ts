import { Component, OnInit } from '@angular/core';
import { Location } from '@angular/common';
import { forkJoin } from 'rxjs';
import { MessageDTO, MessageService, MessageUser } from '../../services/message.service';
import { AuthService } from '../../services/auth.service';
import { ParentService } from '../../services/parent.service';
import { EnseignantService } from '../../services/enseignant.service';
import { ClasseService } from '../../services/classe.service';
import { ToastService } from '../../services/toast.service';

interface ConversationItem {
  user: MessageUser;
  lastMessage: MessageDTO;
  unreadCount: number;
}

@Component({
  selector: 'app-messages',
  templateUrl: './messages.component.html',
  styleUrls: ['./messages.component.css']
})
export class MessagesComponent implements OnInit {
  loading = false;
  conversations: ConversationItem[] = [];
  selectedUser: MessageUser | null = null;
  thread: MessageDTO[] = [];
  recipients: Array<{ id: number; nom: string; prenom: string; role?: string }> = [];
  classes: Array<{ id: number; nom: string }> = [];

  composeDestinataireId: number | null = null;
  composeMessage = '';
  broadcastClasseId: number | null = null;
  broadcastMessage = '';
  composing = false;
  searchTerm = '';

  meId = 0;
  role = '';

  constructor(
    private messageService: MessageService,
    private authService: AuthService,
    private parentService: ParentService,
    private enseignantService: EnseignantService,
    private classeService: ClasseService,
    private toastService: ToastService,
    private location: Location
  ) {}

  ngOnInit(): void {
    this.meId = this.authService.getUserId();
    this.role = this.authService.getRole() || '';
    this.loadConversations();
    this.loadRecipients();
    if (this.canBroadcast()) {
      this.classeService.getAll().subscribe(data => {
        const allClasses = data || [];
        this.classes = this.role === 'ENSEIGNANT'
          ? allClasses.filter(c => c.enseignantPrincipal?.id === this.meId)
          : allClasses;
      });
    }
  }

  loadConversations(): void {
    this.loading = true;
    forkJoin({
      inbox: this.messageService.getInbox(),
      sent: this.messageService.getSent()
    }).subscribe({
      next: ({ inbox, sent }) => {
        const merged = [...inbox, ...sent];
        const map = new Map<number, ConversationItem>();

        merged.forEach(msg => {
          const other = this.getOtherUser(msg);
          if (!other) return;

          const existing = map.get(other.id);
          const isUnreadForMe = !this.isMessageRead(msg) && msg.destinataire?.id === this.meId;

          if (!existing) {
            map.set(other.id, {
              user: other,
              lastMessage: msg,
              unreadCount: isUnreadForMe ? 1 : 0
            });
            return;
          }

          if (new Date(msg.date).getTime() > new Date(existing.lastMessage.date).getTime()) {
            existing.lastMessage = msg;
          }
          if (isUnreadForMe) existing.unreadCount++;
        });

        this.conversations = Array.from(map.values())
          .sort((a, b) => new Date(b.lastMessage.date).getTime() - new Date(a.lastMessage.date).getTime());

        if (!this.selectedUser && this.conversations.length > 0) {
          this.selectConversation(this.conversations[0].user);
        }
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.toastService.error('Impossible de charger les messages');
      }
    });
  }

  loadRecipients(): void {
    if (this.role === 'PARENT') {
      // Charger tous les enseignants directement — plus simple et fiable
      this.enseignantService.getAll().subscribe({
        next: (all) => {
          this.recipients = (all || []).filter((u: any) => u.active !== false);
        },
        error: () => {
          this.recipients = [];
        }
      });
    } else if (this.role === 'ADMIN') {
      forkJoin({
        parents: this.parentService.getAll(),
        enseignants: this.enseignantService.getAll()
      }).subscribe({
        next: ({ parents, enseignants }) => {
          const merged = [...(parents || []), ...(enseignants || [])]
            .filter((u: any) => u.active !== false);
          const unique = new Map<number, { id: number; nom: string; prenom: string }>();
          merged.forEach((u: any) => {
            if (u?.id && !unique.has(u.id)) {
              unique.set(u.id, { id: u.id, nom: u.nom, prenom: u.prenom });
            }
          });
          this.recipients = Array.from(unique.values());
        },
        error: () => {
          this.recipients = [];
        }
      });
    } else {
      this.parentService.getAll().subscribe(data => {
        const all = data || [];
        this.recipients = all.filter((u: any) => u.active !== false);
      });
    }
  }

  selectConversation(user: MessageUser): void {
    this.selectedUser = user;
    this.messageService.getThread(user.id).subscribe({
      next: (messages) => {
        this.thread = messages;
        const unread = messages.filter(m => !this.isMessageRead(m) && m.destinataire?.id === this.meId);
        unread.forEach(m => {
          this.messageService.markRead(m.id).subscribe({ next: () => {}, error: () => {} });
        });
        this.loadConversations();
      },
      error: (err) => {
        const status = err?.status;
        if (status === 403 || status === 404) {
          this.conversations = this.conversations.filter(c => c.user.id !== user.id);
          this.thread = [];
          if (this.selectedUser?.id === user.id) {
            this.selectedUser = null;
            if (this.conversations.length > 0) {
              this.selectConversation(this.conversations[0].user);
            }
          }
          this.toastService.error("Cette conversation n'est plus accessible");
          return;
        }
        this.toastService.error('Impossible de charger la conversation');
      }
    });
  }

  sendMessage(): void {
    const destinataireId = this.selectedUser?.id || this.composeDestinataireId;
    if (!destinataireId || !this.composeMessage.trim()) {
      this.toastService.error('Destinataire et message obligatoires');
      return;
    }

    this.messageService.send(destinataireId, this.composeMessage.trim()).subscribe({
      next: () => {
        this.composeMessage = '';
        this.composeDestinataireId = null;
        this.composing = false;
        this.loadConversations();
        if (this.selectedUser) this.selectConversation(this.selectedUser);
        this.toastService.success('Message envoyé');
      },
      error: (err) => this.toastService.error(err.error?.message || 'Erreur lors de l\'envoi')
    });
  }

  sendBroadcast(): void {
    if (!this.broadcastClasseId || !this.broadcastMessage.trim()) {
      this.toastService.error('Classe et message sont obligatoires');
      return;
    }

    this.messageService.broadcast(this.broadcastClasseId, this.broadcastMessage.trim()).subscribe({
      next: (res) => {
        this.broadcastMessage = '';
        this.broadcastClasseId = null;
        this.toastService.success(`${res.sentCount} message(s) diffusé(s)`);
        this.loadConversations();
      },
      error: (err) => this.toastService.error(err.error?.message || 'Erreur lors de la diffusion')
    });
  }

  canBroadcast(): boolean {
    return this.role === 'ADMIN' || this.role === 'ENSEIGNANT';
  }

  get filteredConversations(): ConversationItem[] {
    if (!this.searchTerm.trim()) return this.conversations;
    const term = this.searchTerm.toLowerCase();
    return this.conversations.filter(c =>
      `${c.user.nom} ${c.user.prenom}`.toLowerCase().includes(term) ||
      c.lastMessage.contenu?.toLowerCase().includes(term)
    );
  }

  startNewConversation(): void {
    this.selectedUser = null;
    this.composing = true;
    this.composeMessage = '';
    this.composeDestinataireId = null;
  }

  goBack(): void {
    this.location.back();
  }

  cancelCompose(): void {
    this.composing = false;
    this.composeMessage = '';
    this.composeDestinataireId = null;
  }

  closeConversation(): void {
    this.selectedUser = null;
    this.composing = false;
  }

  deleteMessage(msg: MessageDTO): void {
    if (!confirm('Supprimer ce message ?')) return;
    this.messageService.delete(msg.id).subscribe({
      next: () => {
        this.thread = this.thread.filter(m => m.id !== msg.id);
        // Si plus de messages dans le thread, recharger les conversations
        if (this.thread.length === 0) {
          this.selectedUser = null;
          this.loadConversations();
        }
        this.toastService.success('Message supprimé');
      },
      error: () => this.toastService.error('Erreur lors de la suppression')
    });
  }

  deleteConversation(): void {
    if (!this.selectedUser) return;
    if (!confirm(`Supprimer toute la conversation avec ${this.selectedUser.nom} ${this.selectedUser.prenom} ?`)) return;
    this.messageService.deleteConversation(this.selectedUser.id).subscribe({
      next: () => {
        this.conversations = this.conversations.filter(c => c.user.id !== this.selectedUser?.id);
        this.thread = [];
        this.selectedUser = null;
        this.toastService.success('Conversation supprimée');
      },
      error: () => this.toastService.error('Erreur lors de la suppression')
    });
  }

 onEnterSend(event: Event): void {
   const e = event as KeyboardEvent;
   if (!e.shiftKey) {
     e.preventDefault();
     this.sendMessage();
   }
 }

  getInitials(user: MessageUser): string {
    return `${(user.nom || '').charAt(0)}${(user.prenom || '').charAt(0)}`.toUpperCase();
  }

  getRoleClass(role: string): string {
    const r = (role || '').toUpperCase();
    if (r.includes('ADMIN')) return 'admin';
    if (r.includes('ENSEIGNANT')) return 'enseignant';
    return 'parent';
  }

  getRoleLabel(role: string): string {
    const r = (role || '').toUpperCase().replace('ROLE_', '');
    if (r === 'ADMIN') return 'Administrateur';
    if (r === 'ENSEIGNANT') return 'Enseignant';
    if (r === 'PARENT') return 'Parent';
    return role;
  }

  private isMessageRead(message: MessageDTO): boolean {
    return message.read === true || message.isRead === true;
  }

  private getOtherUser(message: MessageDTO): MessageUser | null {
    if (!message.expediteur || !message.destinataire) return null;
    return message.expediteur.id === this.meId ? message.destinataire : message.expediteur;
  }
}
