import { Component, OnInit } from '@angular/core';
import { ClasseService } from '../../../services/classe.service';
import { EleveService } from '../../../services/eleve.service';

declare var bootstrap: any;

@Component({
  selector: 'app-classe',
  templateUrl: './classe.component.html',
  styleUrls: ['./classe.component.css']
})
export class ClasseComponent implements OnInit {

  classes: any[] = [];
  eleves: any[] = [];
  elevesDisponibles: any[] = [];
  elevesDeClasse: any[] = [];
  currentClasse: any = {};
  selectedClasseForEleves: any | null = null;
  selectedEleveId: number | null = null;
  editing = false;
  loading = false;
  saving = false;
  loadingElevesGestion = false;
  assigningEleve = false;
  errorMessage = '';
  successMessage = '';

  // ── Confirmation personnalisée ──
  showConfirm = false;
  confirmMessage = '';
  private confirmCallback: (() => void) | null = null;

  constructor(
    private classeService: ClasseService,
    private eleveService: EleveService
  ) {}

  ngOnInit(): void {
    this.loadClasses();
    this.loadEleves();
  }

  // ════════════════════════════════════════════
  // CONFIRMATION DIALOG
  // ════════════════════════════════════════════

  private openConfirm(message: string, callback: () => void): void {
    this.confirmMessage = message;
    this.confirmCallback = callback;
    this.showConfirm = true;
  }

  doConfirm(): void {
    this.showConfirm = false;
    if (this.confirmCallback) {
      this.confirmCallback();
      this.confirmCallback = null;
    }
  }

  cancelConfirm(): void {
    this.showConfirm = false;
    this.confirmCallback = null;
  }

  // ════════════════════════════════════════════
  // CLASSES
  // ════════════════════════════════════════════

  loadClasses(): void {
    this.loading = true;
    this.classeService.getAll().subscribe({
      next: (data) => { this.classes = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  loadEleves(): void {
    this.eleveService.getAllEleves().subscribe({
      next: (data) => this.eleves = data || [],
      error: () => this.eleves = []
    });
  }

  openAdd(): void {
    this.editing = false;
    this.errorMessage = '';
    this.currentClasse = { nom: '', anneeScalaire: '' };
    new bootstrap.Modal(document.getElementById('classeModal')).show();
  }

  openEdit(c: any): void {
    this.editing = true;
    this.errorMessage = '';
    this.currentClasse = {
      id: c.id,
      nom: c.nom,
      anneeScalaire: c.anneeScalaire
    };
    new bootstrap.Modal(document.getElementById('classeModal')).show();
  }

  closeModal(): void {
    bootstrap.Modal.getInstance(document.getElementById('classeModal'))?.hide();
  }

  saveClasse(): void {
    if (!this.currentClasse.nom) {
      this.errorMessage = 'Le nom est obligatoire';
      return;
    }
    this.saving = true;
    this.errorMessage = '';

    const obs = this.editing
      ? this.classeService.update(this.currentClasse.id, this.currentClasse)
      : this.classeService.create(this.currentClasse);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editing) {
          const idx = this.classes.findIndex(c => c.id === this.currentClasse.id);
          if (idx !== -1) this.classes[idx] = result;
          this.classes = [...this.classes];
        } else {
          this.classes = [result, ...this.classes];
        }
        this.closeModal();
        this.successMessage = this.editing ? 'Classe modifiée' : 'Classe ajoutée';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err.error?.message || 'Erreur';
      }
    });
  }

  confirmDelete(id: number): void {
    this.openConfirm(
      'Supprimer cette classe ? Cette action est irréversible.',
      () => {
        this.classeService.delete(id).subscribe({
          next: () => {
            this.classes = this.classes.filter(c => c.id !== id);
            this.successMessage = 'Classe supprimée';
            setTimeout(() => this.successMessage = '', 3000);
          },
          error: (err) => {
            this.errorMessage = err.error?.message || 'Erreur lors de la suppression';
          }
        });
      }
    );
  }

  // ════════════════════════════════════════════
  // GESTION ÉLÈVES
  // ════════════════════════════════════════════

  openManageEleves(c: any): void {
    this.selectedClasseForEleves = c;
    this.selectedEleveId = null;
    this.errorMessage = '';
    this.loadElevesForSelectedClasse();
    new bootstrap.Modal(document.getElementById('classeElevesModal')).show();
  }

  loadElevesForSelectedClasse(): void {
    if (!this.selectedClasseForEleves?.id) {
      this.elevesDeClasse = [];
      this.elevesDisponibles = [];
      return;
    }
    this.loadingElevesGestion = true;
    this.classeService.getById(this.selectedClasseForEleves.id).subscribe({
      next: (detail) => {
        this.elevesDeClasse = detail?.eleves || [];
        const currentClassId = this.selectedClasseForEleves.id;
        this.elevesDisponibles = (this.eleves || [])
          .filter(e => e.classe?.id !== currentClassId)
          .sort((a, b) => {
            const byNom = `${a.nom || ''} ${a.prenom || ''}`.localeCompare(
              `${b.nom || ''} ${b.prenom || ''}`
            );
            if (byNom !== 0) return byNom;
            return (a.id || 0) - (b.id || 0);
          });
        this.loadingElevesGestion = false;
      },
      error: () => {
        this.loadingElevesGestion = false;
        this.elevesDeClasse = [];
        this.elevesDisponibles = [];
        this.errorMessage = 'Impossible de charger les élèves de cette classe';
      }
    });
  }

  addEleveToClasse(): void {
    if (!this.selectedClasseForEleves?.id || !this.selectedEleveId) return;
    this.assigningEleve = true;
    this.errorMessage = '';
    this.classeService.bulkAddStudents(
      this.selectedClasseForEleves.id,
      [this.selectedEleveId]
    ).subscribe({
      next: () => {
        this.assigningEleve = false;
        this.selectedEleveId = null;
        this.loadClasses();
        this.loadEleves();
        this.loadElevesForSelectedClasse();
        this.successMessage = 'Élève affecté à la classe';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.assigningEleve = false;
        this.errorMessage = err.error?.message || "Erreur lors de l'affectation de l'élève";
      }
    });
  }

  removeEleveFromClasse(eleve: any): void {
    if (!this.selectedClasseForEleves?.id || !eleve?.id) return;
    this.openConfirm(
      `Retirer ${eleve.nom} ${eleve.prenom} de ${this.selectedClasseForEleves.nom} ?`,
      () => {
        this.classeService.removeStudent(
          this.selectedClasseForEleves.id,
          eleve.id
        ).subscribe({
          next: () => {
            this.loadClasses();
            this.loadEleves();
            this.loadElevesForSelectedClasse();
            this.successMessage = 'Élève retiré de la classe';
            setTimeout(() => this.successMessage = '', 3000);
          },
          error: (err) => {
            this.errorMessage = err.error?.message || "Erreur lors du retrait de l'élève";
          }
        });
      }
    );
  }
}
