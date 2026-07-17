import { Component, OnInit } from '@angular/core';
import { EmploiTempsService } from '../../services/emploi-temps.service';
import { ClasseService } from '../../services/classe.service';
import { MatiereService } from '../../services/matiere.service';
import { EnseignantService } from '../../services/enseignant.service';
import { AuthService } from '../../services/auth.service';
import { ApiService } from '../../services/api.service';

@Component({
  selector: 'app-emploi-temps',
  templateUrl: './emploi-temps.component.html',
  styleUrls: ['./emploi-temps.component.css']
})
export class EmploiTempsComponent implements OnInit {

  slots: any[] = [];
  classes: any[] = [];
  matieres: any[] = [];
  enseignants: any[] = [];

  // Pour le parent : classes de ses enfants
  classesEnfants: any[] = [];

  selectedClasseId: number | null = null;

  currentSlot: any = {};
  editingId: number | null = null;

  // ── États UI ─────────────────────────────────────────────────────────────
  showForm        = false;
  showDeleteModal = false;
  slotToDeleteId: number | null = null;

  loading  = false;
  saving   = false;
  errorMessage   = '';
  successMessage = '';

  jours = ['LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI'];

  heures = [
    '08:00','09:00','10:00','11:00',
    '12:00','13:00','14:00','15:00','16:00'
  ];

  private matColors: Record<string, string> = {
    'Arabe':         's-amber',
    'Français':      's-purple',
    'Anglais':       's-teal',
    'Mathématiques': 's-blue',
    'Sport':         's-orange',
    'Informatique':  's-green',
  };

  constructor(
    private emploiService: EmploiTempsService,
    private classeService: ClasseService,
    private matiereService: MatiereService,
    private enseignantService: EnseignantService,
    public authService: AuthService,
    private api: ApiService
  ) {}

  ngOnInit(): void {
    if (this.authService.isAdmin()) {
      // Admin : charge tout pour pouvoir gérer
      this.classeService.getAll().subscribe({ next: d => this.classes = d });
      this.matiereService.getAll().subscribe({ next: d => this.matieres = d });
      this.enseignantService.getAll().subscribe({ next: d => this.enseignants = d });

    } else if (this.authService.isEnseignant()) {
      // Enseignant : consultation de son propre emploi du temps
      this.loading = true;
      this.emploiService.getByEnseignant(this.authService.getUserId()).subscribe({
        next: d => { this.slots = d; this.loading = false; },
        error: () => this.loading = false
      });

    } else if (this.authService.isParent()) {
      // Parent : récupère les classes de ses enfants
      const parentId = this.authService.getUserId();
      this.loading = true;
      this.api.get<any[]>(`/parents/${parentId}/enfants`).subscribe({
        next: enfants => {
          const seen = new Set<number>();
          this.classesEnfants = (enfants || [])
            .filter((e: any) => e.classe?.id)
            .filter((e: any) => {
              if (seen.has(e.classe.id)) return false;
              seen.add(e.classe.id);
              return true;
            })
            .map((e: any) => e.classe);

          if (this.classesEnfants.length > 0) {
            this.selectedClasseId = this.classesEnfants[0].id;
            this.loadSlots();
          } else {
            this.loading = false;
          }
        },
        error: () => this.loading = false
      });
    }
  }

  // ── Chargement des créneaux ───────────────────────────────────────────────
  loadSlots(): void {
    this.slots = [];
    this.cancelForm();
    this.onCancelDelete();
    if (!this.selectedClasseId) return;
    this.loading = true;
    this.emploiService.getByClasse(this.selectedClasseId).subscribe({
      next: d => { this.slots = d; this.loading = false; },
      error: () => this.loading = false
    });
  }

  // ── Calcul rowspan ────────────────────────────────────────────────────────
  rowspanFor(slot: any): number {
    const debut = this.heureToMinutes(slot.heureDebut);
    const fin   = this.heureToMinutes(slot.heureFin);
    if (debut < 0 || fin <= debut) return 1;
    return Math.max(1, Math.round((fin - debut) / 60));
  }

  getSlotStarting(jour: string, heure: string): any {
    return this.slots.find(s => s.jour === jour && s.heureDebut === heure) || null;
  }

  isCovered(jour: string, heure: string): boolean {
    const heureMin = this.heureToMinutes(heure);
    return this.slots.some(s => {
      if (s.jour !== jour) return false;
      const debut = this.heureToMinutes(s.heureDebut);
      const fin   = this.heureToMinutes(s.heureFin);
      return debut < heureMin && heureMin < fin;
    });
  }

  colorFor(nomMatiere: string): string {
    return this.matColors[nomMatiere] || 's-blue';
  }

  // ── Formulaire Ajouter (admin seulement) ──────────────────────────────────
  openAddForm(): void {
    if (!this.authService.isAdmin()) return;
    this.editingId = null;
    this.errorMessage = '';
    this.currentSlot = {
      jour: 'LUNDI',
      heureDebut: '08:00',
      heureFin: '09:00',
      classeId: this.selectedClasseId,
      matiereId: null,
      enseignantId: null,
      salle: ''
    };
    this.showForm = true;
  }

  // ── Formulaire Modifier (admin seulement) ─────────────────────────────────
  openEditForm(slot: any): void {
    if (!this.authService.isAdmin()) return;
    this.editingId = slot.id;
    this.errorMessage = '';
    this.currentSlot = {
      jour:         slot.jour,
      heureDebut:   slot.heureDebut,
      heureFin:     slot.heureFin,
      classeId:     slot.classe?.id ?? this.selectedClasseId,
      matiereId:    slot.matiere?.id ?? null,
      enseignantId: slot.enseignant?.id ?? null,
      salle:        slot.salle ?? ''
    };
    this.showForm = true;
  }

  cancelForm(): void {
    this.showForm     = false;
    this.editingId    = null;
    this.errorMessage = '';
  }

  // ── Durée calculée ────────────────────────────────────────────────────────
  get dureeLabel(): string {
    const debut = this.heureToMinutes(this.currentSlot.heureDebut);
    const fin   = this.heureToMinutes(this.currentSlot.heureFin);
    if (debut < 0 || fin <= debut) return '';
    const diff = fin - debut;
    const h = Math.floor(diff / 60);
    const m = diff % 60;
    if (h > 0 && m > 0) return `${h}h${m.toString().padStart(2,'0')}`;
    if (h > 0) return `${h}h`;
    return `${m} min`;
  }

  // ── Enregistrer (admin seulement) ─────────────────────────────────────────
  save(): void {
    if (!this.authService.isAdmin()) return;

    // Validations
    if (!this.currentSlot.matiereId) {
      this.errorMessage = 'Veuillez choisir une matière.'; return;
    }
    if (!this.currentSlot.enseignantId) {
      this.errorMessage = 'Veuillez choisir un enseignant.'; return;
    }
    if (!this.currentSlot.jour) {
      this.errorMessage = 'Veuillez choisir un jour.'; return;
    }
    const debut = this.heureToMinutes(this.currentSlot.heureDebut);
    const fin   = this.heureToMinutes(this.currentSlot.heureFin);
    if (fin <= debut) {
      this.errorMessage = "L'heure de fin doit être après l'heure de début."; return;
    }

    this.saving = true;
    this.errorMessage = '';

    const payload = { ...this.currentSlot };

    const obs = this.editingId
      ? this.emploiService.update(this.editingId, payload)
      : this.emploiService.create(payload);

    obs.subscribe({
      next: result => {
        this.saving = false;
        if (this.editingId) {
          // Mise à jour locale du slot modifié
          const idx = this.slots.findIndex(s => s.id === this.editingId);
          if (idx !== -1) {
            this.slots[idx] = result;
          }
          this.slots = [...this.slots];
          this.showSuccess('Créneau modifié avec succès.');
        } else {
          // Ajout local du nouveau slot
          this.slots = [...this.slots, result];
          this.showSuccess('Créneau ajouté avec succès.');
        }
        this.cancelForm();
      },
      error: err => {
        this.saving = false;
        this.errorMessage = err?.error?.message || "Erreur lors de l'enregistrement.";
      }
    });
  }

  // ── Supprimer : ouvrir la modale ──────────────────────────────────────────
  confirmDelete(id: number): void {
    if (!this.authService.isAdmin()) return;
    this.slotToDeleteId = id;
    this.showDeleteModal = true;
  }

  // ── Supprimer : confirmer ─────────────────────────────────────────────────
  onConfirmDelete(): void {
    if (!this.slotToDeleteId) return;
    const id = this.slotToDeleteId;
    this.emploiService.delete(id).subscribe({
      next: () => {
        this.slots = this.slots.filter(s => s.id !== id);
        this.showDeleteModal = false;
        this.slotToDeleteId  = null;
        this.showSuccess('Créneau supprimé avec succès.');
      },
      error: err => {
        this.errorMessage    = err?.error?.message || 'Erreur lors de la suppression.';
        this.showDeleteModal = false;
        this.slotToDeleteId  = null;
      }
    });
  }

  // ── Supprimer : annuler ───────────────────────────────────────────────────
  onCancelDelete(): void {
    this.showDeleteModal = false;
    this.slotToDeleteId  = null;
  }

  // ── Helpers ───────────────────────────────────────────────────────────────
  heureToMinutes(heure: string): number {
    if (!heure) return -1;
    const parts = heure.split(':');
    if (parts.length < 2) return -1;
    return parseInt(parts[0], 10) * 60 + parseInt(parts[1], 10);
  }

  private showSuccess(msg: string): void {
    this.successMessage = msg;
    setTimeout(() => this.successMessage = '', 3500);
  }
}
