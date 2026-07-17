import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, of } from 'rxjs';
import { NoteService } from '../services/note.service';
import { AbsenceService } from '../services/absence.service';
import { AnnonceService } from '../services/annonce.service';
import { UsersService } from '../services/user.service';
import { DevoirService } from '../services/devoir.service';
import { EmploiTempsService } from '../services/emploi-temps.service';
import { MessageDTO, MessageService } from '../services/message.service';
import { RendezVousDTO, RendezVousService } from '../services/rendez-vous.service';
import { AuthService } from '../services/auth.service';
import { ProfileData } from '../services/profile.service';
import { TravailDemandeDTO, TravailDemandeService } from '../services/travail-demande.service';

interface EmploiJour {
  jour: string;
  cours: Array<{ heure: string; matiere: string }>;
}

@Component({
  selector: 'app-parent-dashboard',
  templateUrl: './parent-dashboard.component.html',
  styleUrls: ['./parent-dashboard.component.css']
})
export class ParentDashboardComponent implements OnInit {

  selected = 'accueil';
  today = '';

  userId = 0;
  parentDisplayName = 'Parent';
  parentInitials = 'PR';
  parentPhotoUrl = '';
  showProfile = false;
  enfants: any[] = [];
  selectedEnfant: any = null;

  // ── Dropdown enfant ──
  dropdownOpen = false;

  notes: any[] = [];
  absences: any[] = [];
  devoirs: any[] = [];
  annonces: any[] = [];
  messages: MessageDTO[] = [];
  rendezVous: RendezVousDTO[] = [];
  emploiDuTemps: EmploiJour[] = [];
  moyenneGenerale: number | null = null;
  travauxDemandes: TravailDemandeDTO[] = [];
  loadingDashboard = false;
  loadingDevoirs = false;
  loadingTravaux = false;
  dashboardErrorMessage = '';

  constructor(
    private noteService: NoteService,
    private absenceService: AbsenceService,
    private annonceService: AnnonceService,
    private userService: UsersService,
    private devoirService: DevoirService,
    private emploiService: EmploiTempsService,
    private messageService: MessageService,
    private rendezVousService: RendezVousService,
    private travailDemandeService: TravailDemandeService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.today = new Date().toLocaleDateString('fr-FR', {
      weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
    });

    this.userId = this.authService.getUserId();

    const nom       = (localStorage.getItem('nom')       || '').trim();
    const prenom    = (localStorage.getItem('prenom')    || '').trim();
    const email     = (localStorage.getItem('email')     || '').trim();
    const telephone = (localStorage.getItem('telephone') || '').trim();
    const photoUrl  = localStorage.getItem('photoUrl') || '';

    const identity = [prenom, nom].filter(Boolean).join(' ');
    if (identity) {
      this.parentDisplayName = identity;
      this.parentInitials = `${prenom.charAt(0)}${nom.charAt(0)}`.toUpperCase() || 'PR';
    }
    this.parentPhotoUrl = photoUrl;

    console.log('[ParentDashboard] Profil chargé:', { nom, prenom, email, telephone, photoUrl });

    if (this.userId > 0) {
      this.loadData();
    } else {
      this.router.navigate(['/login']);
    }
  }

  // ════════════════════════════════════════════
  // CHARGEMENT DONNÉES
  // ════════════════════════════════════════════

  loadData(): void {
    this.loadingDashboard = true;
    this.dashboardErrorMessage = '';
    let pendingRequests = 4;
    const markDone = () => {
      pendingRequests -= 1;
      if (pendingRequests <= 0) {
        this.loadingDashboard = false;
      }
    };

    console.log('[ParentDashboard] userId =', this.userId);

    this.userService.getEnfantsByParent(this.userId).pipe(
      catchError(() => this.userService.getEnfantsByParentAlt(this.userId).pipe(
        catchError(() => of([]))
      ))
    ).subscribe({
      next: (data: any[]) => {
        console.log('[ParentDashboard] enfants reçus:', data);
        this.enfants = data || [];
        if (this.enfants.length > 0) {
          this.selectedEnfant = this.enfants[0];
          this.loadEnfantData(this.selectedEnfant.id);
        } else {
          this.selectedEnfant = null;
          this.notes = [];
          this.absences = [];
          this.devoirs = [];
          this.emploiDuTemps = [];
          this.moyenneGenerale = null;
        }
        markDone();
      },
      error: () => {
        this.enfants = [];
        this.selectedEnfant = null;
        markDone();
      }
    });

    this.annonceService.getAll().subscribe({
      next: data => {
        this.annonces = (data || []).slice().sort((a: any, b: any) =>
          this.toDateValue(b?.date) - this.toDateValue(a?.date)
        );
        markDone();
      },
      error: () => {
        this.annonces = [];
        markDone();
      }
    });

    this.messageService.getInbox().subscribe({
      next: data => {
        this.messages = (data || []).slice().sort((a, b) =>
          this.toDateValue(b?.date) - this.toDateValue(a?.date)
        );
        markDone();
      },
      error: () => {
        this.messages = [];
        markDone();
      }
    });

    this.rendezVousService.getAll().subscribe({
      next: data => {
        this.rendezVous = (data || []).slice().sort((a, b) =>
          this.toDateTimeValue(a?.date, a?.heure) - this.toDateTimeValue(b?.date, b?.heure)
        );
        markDone();
      },
      error: () => {
        this.rendezVous = [];
        markDone();
      }
    });
  }

  loadEnfantData(enfantId: number): void {
    const enfant = this.enfants.find(e => e.id === enfantId) || this.selectedEnfant;
    this.selectedEnfant = enfant || null;
    const classeId = enfant?.classe?.id;

    this.noteService.getByEleve(enfantId).subscribe({
      next: data => {
        this.notes = (data || []).slice().sort((a: any, b: any) =>
          this.toDateValue(b?.date) - this.toDateValue(a?.date)
        );
      },
      error: () => this.notes = []
    });

    this.noteService.getMoyenne(enfantId).subscribe({
      next: data => this.moyenneGenerale = data?.moyenneGenerale ?? null,
      error: () => this.moyenneGenerale = null
    });

    this.absenceService.getByEleve(enfantId).subscribe({
      next: data => {
        this.absences = (data || []).slice().sort((a: any, b: any) =>
          this.toDateValue(b?.date) - this.toDateValue(a?.date)
        );
      },
      error: () => this.absences = []
    });

    this.loadDevoirsForClasse(classeId);
    this.loadTravauxDemandesForClasse(classeId);

    if (!classeId) {
      this.emploiDuTemps = [];
      return;
    }

    this.emploiService.getPlanning(classeId).subscribe({
      next: (slots: any[]) => {
        this.emploiDuTemps = this.toWeeklyPlanning(slots || []);
      },
      error: () => {
        this.emploiDuTemps = [];
      }
    });
  }

  loadDevoirsForClasse(classeId?: number): void {
    if (!classeId) {
      this.devoirs = [];
      this.loadingDevoirs = false;
      return;
    }
    this.loadingDevoirs = true;
    this.devoirService.getAll(classeId).subscribe({
      next: data => {
        this.devoirs = (data || []).slice().sort((a: any, b: any) =>
          this.toDateValue(a?.dateRemise) - this.toDateValue(b?.dateRemise)
        );
        this.loadingDevoirs = false;
      },
      error: () => {
        this.devoirs = [];
        this.loadingDevoirs = false;
      }
    });
  }

  loadTravauxDemandesForClasse(classeId?: number): void {
    if (!classeId) {
      this.travauxDemandes = [];
      this.loadingTravaux = false;
      return;
    }
    this.loadingTravaux = true;
    this.travailDemandeService.getAll(classeId).subscribe({
      next: data => {
        this.travauxDemandes = (data || []).slice().sort((a: any, b: any) =>
          this.toDateValue(b?.date) - this.toDateValue(a?.date)
        );
        this.loadingTravaux = false;
      },
      error: () => {
        this.travauxDemandes = [];
        this.loadingTravaux = false;
      }
    });
  }

  getTravauxAujourdhui(): TravailDemandeDTO[] {
    const today = new Date().toISOString().split('T')[0];
    return this.travauxDemandes.filter(t => t.date === today);
  }

  // ════════════════════════════════════════════
  // DROPDOWN ENFANT
  // ════════════════════════════════════════════

  toggleEnfantDropdown(): void {
    this.dropdownOpen = !this.dropdownOpen;
  }

  selectEnfant(e: any): void {
    this.dropdownOpen = false;
    this.onEnfantChange(e);
  }

  getEnfantInitials(e: any): string {
    const p = (e?.prenom || '').charAt(0).toUpperCase();
    const n = (e?.nom    || '').charAt(0).toUpperCase();
    return `${p}${n}` || 'EL';
  }

  // ════════════════════════════════════════════
  // GETTERS / COMPUTED
  // ════════════════════════════════════════════

  get unreadCount(): number {
    return this.messages.filter(m => !this.isMessageRead(m)).length;
  }

  get pendingRdvCount(): number {
    return this.rendezVous.filter(r => r.statut === 'EN_ATTENTE').length;
  }

  onEnfantChange(enfant: any): void {
    if (!enfant || !enfant.id) return;
    this.selectedEnfant = enfant;
    this.loadEnfantData(enfant.id);
  }

  getMoyenne(): string {
    if (this.moyenneGenerale !== null && this.moyenneGenerale !== undefined) {
      return Number(this.moyenneGenerale).toFixed(1);
    }
    if (this.notes.length === 0) return '—';
    const sum = this.notes.reduce((acc, n) => acc + n.valeur, 0);
    return (sum / this.notes.length).toFixed(1);
  }

  getNoteClass(valeur: number): string {
    if (valeur >= 14) return 'good';
    if (valeur >= 10) return 'avg';
    return 'bad';
  }

  // ════════════════════════════════════════════
  // NAVIGATION
  // ════════════════════════════════════════════

  ouvrirMessagerie(): void {
    this.router.navigate(['/messages']);
  }

  ouvrirRendezVous(): void {
    this.router.navigate(['/parent/rendezvous']);
  }

  ouvrirAnnonces(): void {
    this.router.navigate(['/annonces']);
  }

  ouvrirDevoirs(): void {
    this.router.navigate(['/parent/devoirs']);
  }

  // ════════════════════════════════════════════
  // TÉLÉCHARGEMENTS
  // ════════════════════════════════════════════

  downloadBulletin(): void {
    const eleveId = this.selectedEnfant?.id;
    if (!eleveId) return;
    this.noteService.getBulletin(eleveId).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `bulletin_${eleveId}.pdf`;
        a.click();
        window.URL.revokeObjectURL(url);
      }
    });
  }

  openDevoirFile(devoir: any): void {
    if (!devoir?.fichierUrl) return;
    const fichierUrl = devoir.fichierUrl as string;
    const fileName = fichierUrl.split('/').pop() || `devoir_${devoir.id}`;

    this.devoirService.downloadDevoirFile(devoir.id).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = fileName;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
      },
      error: () => {
        this.dashboardErrorMessage = 'Erreur lors du téléchargement du fichier.';
      }
    });
  }

  // ════════════════════════════════════════════
  // PROFIL / AUTH
  // ════════════════════════════════════════════

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  onProfileUpdated(data: ProfileData): void {
    const identity = [data.prenom, data.nom].filter(Boolean).join(' ');
    if (identity) {
      this.parentDisplayName = identity;
      this.parentInitials = `${data.prenom.charAt(0)}${data.nom.charAt(0)}`.toUpperCase();
    }
    this.parentPhotoUrl = data.photoUrl || '';
  }

  // ════════════════════════════════════════════
  // EMPLOI DU TEMPS
  // ════════════════════════════════════════════

  private toWeeklyPlanning(slots: any[]): EmploiJour[] {
    const order = ['LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI', 'SAMEDI'];
    const dayMap = new Map<string, EmploiJour>();

    slots.forEach(slot => {
      const rawDay = (slot?.jour || '').toString().toUpperCase();
      if (!rawDay) return;
      if (!dayMap.has(rawDay)) {
        dayMap.set(rawDay, { jour: this.prettyDay(rawDay), cours: [] });
      }
      const heureDebut = slot?.heureDebut || '';
      const heureFin   = slot?.heureFin   || '';
      const heure = heureFin ? `${heureDebut} - ${heureFin}` : heureDebut;
      const matiere = slot?.matiere?.nom || 'Matière';
      dayMap.get(rawDay)?.cours.push({ heure, matiere });
    });

    return Array.from(dayMap.entries())
      .sort((a, b) => {
        const ai = order.indexOf(a[0]);
        const bi = order.indexOf(b[0]);
        if (ai === -1 && bi === -1) return a[0].localeCompare(b[0]);
        if (ai === -1) return 1;
        if (bi === -1) return -1;
        return ai - bi;
      })
      .map(([, jour]) => {
        jour.cours.sort((x, y) => x.heure.localeCompare(y.heure));
        return jour;
      });
  }

  private prettyDay(day: string): string {
    const map: Record<string, string> = {
      LUNDI: 'Lundi', MARDI: 'Mardi', MERCREDI: 'Mercredi',
      JEUDI: 'Jeudi', VENDREDI: 'Vendredi', SAMEDI: 'Samedi', DIMANCHE: 'Dimanche'
    };
    return map[day] || day;
  }

  // ════════════════════════════════════════════
  // UTILITAIRES PRIVÉS
  // ════════════════════════════════════════════

  private isMessageRead(message: MessageDTO): boolean {
    return message.read === true || message.isRead === true;
  }

  private toDateValue(value: string | undefined): number {
    const t = value ? new Date(value).getTime() : 0;
    return Number.isNaN(t) ? 0 : t;
  }

  private toDateTimeValue(dateValue: string | undefined, hourValue: string | undefined): number {
    const raw = `${dateValue || ''} ${hourValue || ''}`.trim();
    const t = raw ? new Date(raw).getTime() : 0;
    return Number.isNaN(t) ? 0 : t;
  }
}
