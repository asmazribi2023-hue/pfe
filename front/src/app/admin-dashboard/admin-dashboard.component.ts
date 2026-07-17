import { Component, OnInit, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { ContactMessageService, ContactMessage } from '../services/contact-message.service';
import { NavigationStateService } from '../services/navigation-state.service';
import { ProfileData } from '../services/profile.service';
import { interval, Subscription } from 'rxjs';

@Component({
  selector: 'app-admin-dashboard',
  templateUrl: './admin-dashboard.component.html',
  styleUrls: ['./admin-dashboard.component.css']
})
export class AdminDashboardComponent implements OnInit, OnDestroy {

  today = '';
  unreadContactCount = 0;
  showContactPanel = false;
  showProfile = false;
  contactMessages: ContactMessage[] = [];
  selectedContact: ContactMessage | null = null;
  adminDisplayName = 'Administrateur';
  adminInitials = 'AD';
  adminPhotoUrl = '';
  private pollSub?: Subscription;

  constructor(
    private authService: AuthService,
    private router: Router,
    private contactMsgService: ContactMessageService,
    private navState: NavigationStateService
  ) {}

  ngOnInit() {
    const d = new Date();
    this.today = d.toLocaleDateString('fr-FR', {
      weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
    });
    
    // Charger le profil depuis localStorage
    const nom = (localStorage.getItem('nom') || '').trim();
    const prenom = (localStorage.getItem('prenom') || '').trim();
    const photoUrl = localStorage.getItem('photoUrl') || '';
    
    const identity = [prenom, nom].filter(Boolean).join(' ');
    if (identity) {
      this.adminDisplayName = identity;
      this.adminInitials = `${prenom.charAt(0)}${nom.charAt(0)}`.toUpperCase() || 'AD';
    }
    this.adminPhotoUrl = photoUrl;
    
    this.loadUnreadCount();
    // Polling toutes les 30 secondes
    this.pollSub = interval(30000).subscribe(() => this.loadUnreadCount());
  }

  ngOnDestroy(): void {
    this.pollSub?.unsubscribe();
  }

  loadUnreadCount(): void {
    this.contactMsgService.getUnreadCount().subscribe({
      next: (res) => this.unreadContactCount = res.count,
      error: () => {}
    });
  }

  openContactPanel(): void {
    this.showContactPanel = true;
    this.selectedContact = null;
    this.contactMsgService.getAll().subscribe({
      next: (msgs) => this.contactMessages = msgs,
      error: () => {}
    });
  }

  closeContactPanel(): void {
    this.showContactPanel = false;
    this.selectedContact = null;
  }

  selectContact(msg: ContactMessage): void {
    this.selectedContact = msg;
    if (!msg.lu) {
      this.contactMsgService.markRead(msg.id).subscribe({
        next: (updated) => {
          msg.lu = true;
          this.unreadContactCount = Math.max(0, this.unreadContactCount - 1);
        },
        error: () => {}
      });
    }
  }

  markAllRead(): void {
    this.contactMsgService.markAllRead().subscribe({
      next: () => {
        this.contactMessages.forEach(m => m.lu = true);
        this.unreadContactCount = 0;
      },
      error: () => {}
    });
  }

  deleteContact(id: number, event: Event): void {
    event.stopPropagation();
    this.contactMsgService.delete(id).subscribe({
      next: () => {
        const msg = this.contactMessages.find(m => m.id === id);
        if (msg && !msg.lu) this.unreadContactCount = Math.max(0, this.unreadContactCount - 1);
        this.contactMessages = this.contactMessages.filter(m => m.id !== id);
        if (this.selectedContact?.id === id) this.selectedContact = null;
      },
      error: () => {}
    });
  }

  addParent(msg: ContactMessage): void {
    // Extraire prénom/nom depuis le champ nom (ex: "Mohamed Zribi" → prenom="Mohamed", nom="Zribi")
    const parts = (msg.nom || '').trim().split(/\s+/);
    const prenom = parts[0] || '';
    const nom    = parts.slice(1).join(' ') || parts[0] || '';

    this.navState.setPrefillParent({
      nom,
      prenom,
      email:     msg.email,
      telephone: ''
    });

    this.closeContactPanel();
    this.router.navigate(['/admin-dashboard/parent']);
  }

  onProfileUpdated(data: ProfileData): void {
    const identity = [data.prenom, data.nom].filter(Boolean).join(' ');
    if (identity) {
      this.adminDisplayName = identity;
      this.adminInitials = `${data.prenom.charAt(0)}${data.nom.charAt(0)}`.toUpperCase();
    }
    this.adminPhotoUrl = data.photoUrl || '';
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
