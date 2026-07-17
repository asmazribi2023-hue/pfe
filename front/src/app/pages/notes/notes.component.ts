import { Component, OnInit } from '@angular/core';
import { NoteService } from '../../services/note.service';
import { ClasseService } from '../../services/classe.service';
import { MatiereService } from '../../services/matiere.service';
import { EleveService } from '../../services/eleve.service';
import { AuthService } from '../../services/auth.service';
import { EmploiTempsService } from '../../services/emploi-temps.service';

declare var bootstrap: any;

@Component({
  selector: 'app-notes',
  templateUrl: './notes.component.html',
  styleUrls: ['./notes.component.css']
})
export class NotesComponent implements OnInit {
  notes: any[] = [];
  classes: any[] = [];
  classesWithEleves: any[] = [];
  selectableClasses: any[] = [];
  matieres: any[] = [];
  eleves: any[] = [];
  currentUserId = 0;
  loadingEleves = false;
  elevesLoadError = '';

  selectedClasseId: number | null = null;
  selectedMatiereId: number | null = null;

  currentNote: any = {};
  editingId: number | null = null;
  pendingDeleteId: number | null = null;   // ← nouveau

  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';

  types = ['CONTROLE', 'DEVOIR', 'EXAMEN'];

  constructor(
    private noteService: NoteService,
    private classeService: ClasseService,
    private matiereService: MatiereService,
    private eleveService: EleveService,
    private emploiService: EmploiTempsService,
    public authService: AuthService
  ) {}

  ngOnInit(): void {
    this.currentUserId = this.authService.getUserId();
    this.classeService.getAll().subscribe({
      next: (data) => {
        this.classes = (data || []).sort((a: any, b: any) => (b.eleveCount || 0) - (a.eleveCount || 0));
        this.classesWithEleves = this.classes.filter(c => (c.eleveCount || 0) > 0);
        this.selectableClasses = this.authService.isAdmin() ? this.classes : this.classesWithEleves;
        if (!this.selectedClasseId && this.selectableClasses.length > 0) {
          this.selectedClasseId = this.selectableClasses[0].id;
          this.refreshElevesForSelectedClasse();
        }
        if (this.selectedClasseId && !this.selectableClasses.some(c => c.id === this.selectedClasseId)) {
          this.selectedClasseId = this.selectableClasses.length > 0 ? this.selectableClasses[0].id : null;
          this.refreshElevesForSelectedClasse();
        }
      }
    });
    this.loadMatieres();
  }

  onClasseChange(): void {
    this.notes = [];
    this.refreshElevesForSelectedClasse();
    if (this.selectedMatiereId) {
      this.loadNotes();
    }
  }

  loadNotes(): void {
    this.refreshElevesForSelectedClasse();
    if (!this.selectedClasseId || !this.selectedMatiereId) {
      this.notes = [];
      return;
    }
    this.loading = true;
    this.noteService.getAll(this.selectedClasseId, this.selectedMatiereId).subscribe({
      next: (data) => { this.notes = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  openAdd(): void {
    if (!(this.authService.isAdmin() || this.authService.isEnseignant())) return;
    if (!this.selectedClasseId) {
      this.errorMessage = 'Aucune classe avec élèves disponibles pour saisir des notes.';
      return;
    }
    this.editingId = null;
    this.errorMessage = '';
    this.currentNote = {
      eleveId: null, matiereId: this.selectedMatiereId,
      valeur: null, coefficient: 1, type: 'CONTROLE',
      date: new Date().toISOString().substring(0, 10)
    };
    this.refreshElevesForSelectedClasse();
    this.openModal();
  }

  openEdit(n: any): void {
    if (!this.canManageNote(n)) return;
    this.editingId = n.id;
    this.errorMessage = '';
    this.currentNote = {
      eleveId: n.eleve?.id, matiereId: n.matiere?.id,
      valeur: n.valeur, coefficient: n.coefficient,
      type: n.type, date: n.date
    };
    this.openModal();
  }

  closeModal(): void {
    this.getModalInstance('noteModal')?.hide();
  }

  save(): void {
    this.saving = true;
    this.errorMessage = '';
    const obs = this.editingId
      ? this.noteService.update(this.editingId, this.currentNote)
      : this.noteService.create(this.currentNote);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editingId) {
          const idx = this.notes.findIndex(n => n.id === this.editingId);
          if (idx !== -1) this.notes[idx] = result;
          this.notes = [...this.notes];
        } else {
          this.notes = [result, ...this.notes];
        }
        this.closeModal();
        this.successMessage = 'Note enregistrée';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => { this.saving = false; this.errorMessage = err.error?.message || 'Erreur'; }
    });
  }

  // ── Suppression avec modale ──────────────────────────────────────────────

  confirmDelete(id: number): void {
    const note = this.notes.find(n => n.id === id);
    if (!this.canManageNote(note)) return;
    this.pendingDeleteId = id;
    this.getModalInstance('confirmDeleteModal')?.show();
  }

  executeDelete(): void {
    this.getModalInstance('confirmDeleteModal')?.hide();
    if (this.pendingDeleteId == null) return;

    const idToDelete = this.pendingDeleteId;
    this.pendingDeleteId = null;

    this.noteService.delete(idToDelete).subscribe({
      next: () => {
        this.notes = this.notes.filter(n => n.id !== idToDelete);
        this.successMessage = 'Note supprimée';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => { this.errorMessage = err.error?.message || 'Erreur lors de la suppression'; }
    });
  }

  cancelDelete(): void {
    this.pendingDeleteId = null;
    this.getModalInstance('confirmDeleteModal')?.hide();
  }

  // ────────────────────────────────────────────────────────────────────────

  downloadBulletin(eleveId: number): void {
    this.noteService.getBulletin(eleveId).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `bulletin_${eleveId}.pdf`;
        a.click();
        window.URL.revokeObjectURL(url);
      },
      error: () => { this.errorMessage = 'Erreur lors du téléchargement du bulletin'; }
    });
  }

  canManageNote(n: any): boolean {
    if (this.authService.isAdmin()) return true;
    if (!this.authService.isEnseignant()) return false;
    const ownerId = n?.enseignant?.id;
    return ownerId ? ownerId === this.currentUserId : true;
  }

  getSelectedClasseEleveCount(): number {
    if (!this.selectedClasseId) return 0;
    const current = this.classes.find(c => c.id === this.selectedClasseId);
    return current?.eleveCount || 0;
  }

  isSaveDisabled(): boolean {
    return this.saving || this.loadingEleves || this.eleves.length === 0
      || !this.currentNote?.eleveId
      || this.currentNote?.valeur == null
      || this.currentNote?.coefficient == null;
  }

  private refreshElevesForSelectedClasse(): void {
    if (!this.selectedClasseId) {
      this.eleves = [];
      this.loadingEleves = false;
      this.elevesLoadError = '';
      return;
    }
    this.loadingEleves = true;
    this.elevesLoadError = '';
    this.eleveService.getAllEleves(undefined, this.selectedClasseId).subscribe({
      next: (d) => {
        this.eleves = d || [];
        if (this.currentNote?.eleveId && !this.eleves.some(e => e.id === this.currentNote.eleveId)) {
          this.currentNote.eleveId = null;
        }
        this.loadingEleves = false;
      },
      error: () => {
        this.eleves = [];
        this.loadingEleves = false;
        this.elevesLoadError = 'Impossible de charger les élèves pour cette classe.';
      }
    });
  }

  private openModal(): void {
    const modal = this.getModalInstance('noteModal');
    if (!modal) {
      this.errorMessage = 'Fenêtre indisponible. Rechargez la page.';
      return;
    }
    modal.show();
  }

  private getModalInstance(id: string): any | null {
    const el = document.getElementById(id);
    if (!el || typeof bootstrap === 'undefined') return null;
    return bootstrap.Modal.getOrCreateInstance(el);
  }

  private loadMatieres(): void {
    if (!this.authService.isEnseignant()) {
      this.matiereService.getAll().subscribe({ next: (d) => this.matieres = d || [] });
      return;
    }
    this.emploiService.getByEnseignant(this.currentUserId).subscribe({
      next: (slots) => {
        const byId = new Map<number, any>();
        (slots || []).forEach((slot: any) => {
          const matiere = slot?.matiere;
          if (matiere?.id && !byId.has(matiere.id)) byId.set(matiere.id, matiere);
        });
        this.matieres = Array.from(byId.values());
      },
      error: () => { this.matieres = []; }
    });
  }
}
