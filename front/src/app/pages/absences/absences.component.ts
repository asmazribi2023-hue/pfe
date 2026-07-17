import { Component, OnInit } from '@angular/core';
import { AbsenceService } from '../../services/absence.service';
import { ClasseService } from '../../services/classe.service';
import { EleveService } from '../../services/eleve.service';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';
import { ConfirmDialogService } from '../../services/confirm-dialog.service';

@Component({
  selector: 'app-absences',
  templateUrl: './absences.component.html',
  styleUrls: ['./absences.component.css']
})
export class AbsencesComponent implements OnInit {
  // Attendance form
  classes: any[] = [];
  classesWithEleves: any[] = [];
  selectedClasseId: number | null = null;
  selectedDate = new Date().toISOString().substring(0, 10);
  selectedSeance = 'MATIN';
  eleves: any[] = [];
  attendance: { [eleveId: number]: { absent: boolean; motif: string } } = {};
  loadingEleves = false;
  saving = false;

  // History
  history: any[] = [];
  loadingHistory = false;
  filterDateDebut = '';
  filterDateFin = '';

  // Modal ajout absence individuelle
  showAddModal = false;
  addForm = { eleveId: null as number | null, date: new Date().toISOString().substring(0, 10), seance: 'MATIN', motif: '' };
  savingAdd = false;

  successMessage = '';
  errorMessage = '';

  constructor(
    private absenceService: AbsenceService,
    private classeService: ClasseService,
    private eleveService: EleveService,
    public authService: AuthService,
    private toastService: ToastService,
    private confirmDialogService: ConfirmDialogService
  ) {}

  ngOnInit(): void {
    this.classeService.getAll().subscribe({
      next: (data) => {
        const allClasses = data || [];
        const currentUserId = this.authService.getUserId();
        this.classes = (this.authService.isEnseignant()
          ? allClasses.filter((c: any) =>
              c.enseignants?.some((e: any) => e.id === currentUserId)
              || c.enseignantPrincipal?.id === currentUserId
            )
          : allClasses
        ).sort((a: any, b: any) => (b.eleveCount || 0) - (a.eleveCount || 0));
        this.classesWithEleves = this.classes.filter(c => (c.eleveCount || 0) > 0);
        if (this.selectedClasseId && !this.classes.some(c => c.id === this.selectedClasseId)) {
          this.selectedClasseId = null;
          this.eleves = [];
          this.history = [];
        }
        if (!this.selectedClasseId && this.classesWithEleves.length > 0) {
          this.selectedClasseId = this.classesWithEleves[0].id;
          this.loadClasseEleves();
        }
        if (this.selectedClasseId && !this.classesWithEleves.some(c => c.id === this.selectedClasseId)) {
          this.selectedClasseId = this.classesWithEleves.length > 0 ? this.classesWithEleves[0].id : null;
          this.loadClasseEleves();
        }
      }
    });
  }

  canManageAbsences(): boolean {
    return this.authService.isAdmin() || this.authService.isEnseignant();
  }

  loadClasseEleves(): void {
    if (!this.selectedClasseId) {
      this.eleves = [];
      this.history = [];
      this.attendance = {};
      return;
    }
    this.loadingEleves = true;
    this.attendance = {};
    this.errorMessage = '';

    this.eleveService.getAllEleves(undefined, this.selectedClasseId).subscribe({
      next: (eleves) => {
        this.eleves = eleves;
        if (eleves.length === 0) {
          this.loadingEleves = false;
          this.loadHistory();
          return;
        }
        eleves.forEach(e => {
          this.attendance[e.id] = { absent: false, motif: '' };
        });
        this.absenceService.getExisting(this.selectedClasseId!, this.selectedDate, this.selectedSeance).subscribe({
          next: (existing) => {
            existing.forEach(a => {
              if (this.attendance[a.eleve.id]) {
                this.attendance[a.eleve.id].absent = true;
                this.attendance[a.eleve.id].motif = a.motif || '';
              }
            });
            this.loadingEleves = false;
          },
          error: () => {
            this.loadingEleves = false;
            this.errorMessage = 'Impossible de charger les absences existantes pour cette classe.';
          }
        });
      },
      error: () => {
        this.eleves = [];
        this.loadingEleves = false;
        this.errorMessage = 'Impossible de charger les élèves de cette classe.';
      }
    });

    this.loadHistory();
  }

  loadHistory(): void {
    if (!this.selectedClasseId) return;
    this.loadingHistory = true;
    this.absenceService.getAll(undefined, this.selectedClasseId,
      this.filterDateDebut || undefined, this.filterDateFin || undefined).subscribe({
      next: (data) => { this.history = data; this.loadingHistory = false; },
      error: () => { this.loadingHistory = false; }
    });
  }

  enregistrer(): void {
    if (!this.canManageAbsences()) {
      this.errorMessage = 'Action non autorisée.';
      return;
    }
    const absents = this.eleves
      .filter(e => this.getAttendanceEntry(e.id).absent)
      .map(e => ({ eleveId: e.id, motif: this.getAttendanceEntry(e.id).motif || '' }));

    this.saving = true;
    this.errorMessage = '';
    this.absenceService.bulkUpsert(this.selectedClasseId!, this.selectedDate, this.selectedSeance, absents).subscribe({
      next: () => {
        this.saving = false;
        this.successMessage = absents.length > 0
          ? `${absents.length} absence(s) enregistrée(s)`
          : 'Présences enregistrées (aucune absence)';
        setTimeout(() => this.successMessage = '', 3000);
        this.loadHistory();
      },
      error: (err) => { this.saving = false; this.errorMessage = err.error?.message || 'Erreur'; }
    });
  }

  // ── Modal ajout absence individuelle ──────────────────────────
  openAddModal(): void {
    this.addForm = {
      eleveId: this.eleves.length > 0 ? this.eleves[0].id : null,
      date: this.selectedDate,
      seance: this.selectedSeance,
      motif: ''
    };
    this.showAddModal = true;
  }

  saveAbsence(): void {
    if (!this.addForm.eleveId || !this.addForm.date) {
      this.toastService.error('Élève et date sont obligatoires');
      return;
    }
    this.savingAdd = true;
    this.absenceService.bulkUpsert(
      this.selectedClasseId!,
      this.addForm.date,
      this.addForm.seance,
      [{ eleveId: this.addForm.eleveId, motif: this.addForm.motif || '' }]
    ).subscribe({
      next: () => {
        this.savingAdd = false;
        this.showAddModal = false;
        this.toastService.success('Absence ajoutée');
        this.loadHistory();
        this.loadClasseEleves();
      },
      error: (err) => {
        this.savingAdd = false;
        this.toastService.error(err.error?.message || 'Erreur lors de l\'ajout');
      }
    });
  }

  updateAbsence(id: number, motif: string, seance: string): void {
    if (!this.canManageAbsences()) return;
    this.absenceService.update(id, motif, seance).subscribe({
      next: (updated) => {
        const idx = this.history.findIndex(a => a.id === id);
        if (idx !== -1) this.history[idx] = updated;
        this.history = [...this.history];
      }
    });
  }

  confirmDeleteAbsence(id: number): void {
    if (!this.canManageAbsences()) return;
    this.confirmDialogService.confirmDelete('Supprimer cette absence ?').then(confirmed => {
      if (!confirmed) return;
      this.absenceService.delete(id).subscribe({
        next: () => {
          this.history = this.history.filter(a => a.id !== id);
          this.toastService.success('Absence supprimée');
        },
        error: (err) => this.toastService.error(err.error?.message || 'Erreur')
      });
    });
  }

  getAttendanceEntry(eleveId: number): { absent: boolean; motif: string } {
    if (!this.attendance[eleveId]) {
      this.attendance[eleveId] = { absent: false, motif: '' };
    }


    return this.attendance[eleveId];
  }
}
