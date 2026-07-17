import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { MessageService } from '../services/message.service';
import { AbsenceService } from '../services/absence.service';
import { ClasseService } from '../services/classe.service';
import { EmploiTempsService } from '../services/emploi-temps.service';
import { ProfileData } from '../services/profile.service';

@Component({
  selector: 'app-enseignant-dashboard',
  templateUrl: './enseignant-dashboard.component.html',
  styleUrls: ['./enseignant-dashboard.component.css']
})
export class EnseignantDashboardComponent implements OnInit {
  today: string = new Date().toLocaleDateString('fr-FR', {
    weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
  });
  teacherDisplayName = 'Enseignant';
  teacherInitials = 'EN';
  teacherPhotoUrl = '';
  absencesCount = 0;
  unreadCount = 0;
  showProfile = false;
  sidebarCollapsed = false;

  constructor(
    private authService: AuthService,
    private messageService: MessageService,
    private absenceService: AbsenceService,
    private classeService: ClasseService,
    private emploiService: EmploiTempsService,
    private router: Router
  ) {}

  ngOnInit(): void {
    console.log('[EnseignantDashboard] ngOnInit called');
    
    const nom      = (localStorage.getItem('nom')      || '').trim();
    const prenom   = (localStorage.getItem('prenom')   || '').trim();
    const email    = (localStorage.getItem('email')    || '').trim();
    const telephone = (localStorage.getItem('telephone') || '').trim();
    const photoUrl = localStorage.getItem('photoUrl') || '';
    
    console.log('[EnseignantDashboard] userId from localStorage:', localStorage.getItem('userId'));
    console.log('[EnseignantDashboard] token from localStorage:', localStorage.getItem('accessToken') ? 'EXISTS' : 'NULL');
    console.log('[EnseignantDashboard] role from localStorage:', localStorage.getItem('role'));
    console.log('[EnseignantDashboard] Profil chargé:', { nom, prenom, email, telephone, photoUrl });
    
    const identity = [prenom, nom].filter(Boolean).join(' ');
    if (identity) {
      this.teacherDisplayName = identity;
      this.teacherInitials = `${prenom.charAt(0)}${nom.charAt(0)}`.toUpperCase() || 'EN';
    }

    this.loadAbsenceBadge();
    this.messageService.getInbox().subscribe({
      next: (data) => {
        const inbox = data || [];
        this.unreadCount = inbox.filter(m => m.read !== true && m.isRead !== true).length;
      },
      error: () => this.unreadCount = 0
    });
  }

  private loadAbsenceBadge(): void {
    const teacherId = this.authService.getUserId();
    if (!teacherId) {
      this.absencesCount = 0;
      return;
    }

    forkJoin({
      classes: this.classeService.getAll(),
      emploi: this.emploiService.getByEnseignant(teacherId)
    }).subscribe({
      next: ({ classes, emploi }) => {
        const classIds = new Set<number>();
        (classes || []).forEach((c: any) => {
          if (c?.enseignantPrincipal?.id === teacherId && c?.id) {
            classIds.add(c.id);
          }
        });
        (emploi || []).forEach((slot: any) => {
          const id = slot?.classe?.id;
          if (id) {
            classIds.add(id);
          }
        });

        const requests = Array.from(classIds).map(id => this.absenceService.getAll(undefined, id));
        if (requests.length === 0) {
          this.absencesCount = 0;
          return;
        }

        forkJoin(requests.length > 0 ? requests : [of([])]).subscribe({
          next: (results) => {
            this.absencesCount = (results || []).reduce((sum, arr) => sum + ((arr || []).length), 0);
          },
          error: () => {
            this.absencesCount = 0;
          }
        });
      },
      error: () => {
        this.absencesCount = 0;
      }
    });
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  onProfileUpdated(data: ProfileData): void {
    const identity = [data.prenom, data.nom].filter(Boolean).join(' ');
    if (identity) {
      this.teacherDisplayName = identity;
      this.teacherInitials = `${data.prenom.charAt(0)}${data.nom.charAt(0)}`.toUpperCase();
    }
    this.teacherPhotoUrl = data.photoUrl || '';
  }
}
