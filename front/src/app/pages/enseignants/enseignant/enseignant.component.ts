import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { EnseignantService } from '../../../services/enseignant.service';
import { ClasseService } from '../../../services/classe.service';
import { MatiereService } from '../../../services/matiere.service';
import { ToastService } from '../../../services/toast.service';
import { ConfirmDialogService } from '../../../services/confirm-dialog.service';

declare var bootstrap: any;

@Component({
  selector: 'app-enseignant',
  templateUrl: './enseignant.component.html',
  styleUrls: ['./enseignant.component.css']
})
export class EnseignantComponent implements OnInit {
  enseignants: any[] = [];
  classes: any[] = [];
  matieres: any[] = []; // Liste des matières
  form: FormGroup;
  editingId: number | null = null;
  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';
  searchTerm = '';
  private searchSubject = new Subject<string>();

  // Affectation classes — sélection multiple
  selectedTeacherForClasse: any | null = null;
  selectedClasseIds: number[] = [];
  assigningClasse = false;

  constructor(
    private fb: FormBuilder,
    private enseignantService: EnseignantService,
    private classeService: ClasseService,
    private matiereService: MatiereService,
    private toastService: ToastService,
    private confirmDialogService: ConfirmDialogService
  ) {
    this.form = this.fb.group({
      nom:        ['', Validators.required],
      prenom:     ['', Validators.required],
      email:      ['', [Validators.required, Validators.email]],
      telephone:  [''],
      motDePasse: [''],
      specialite: [''], // Maintenant une sélection de matière
      matricule:  ['']
      // grade supprimé
    });
  }

  ngOnInit(): void {
    this.loadEnseignants();
    this.loadClasses();
    this.loadMatieres(); // Charger les matières
    this.searchSubject.pipe(debounceTime(300), distinctUntilChanged())
      .subscribe(term => this.loadEnseignants(term));
  }

  loadEnseignants(search?: string): void {
    this.loading = true;
    this.enseignantService.getAll(search).subscribe({
      next: (data) => { this.enseignants = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  loadClasses(): void {
    this.classeService.getAll().subscribe({
      next: (data) => this.classes = data || [],
      error: () => this.classes = []
    });
  }

  loadMatieres(): void {
    this.matiereService.getAll().subscribe({
      next: (data) => this.matieres = data || [],
      error: () => this.matieres = []
    });
  }

  onSearch(term: string): void {
    this.searchSubject.next(term);
  }

  // ── Modal ajouter / modifier ──────────────────────────────────────────────
  openAddModal(): void {
    this.editingId = null;
    this.errorMessage = '';
    this.form.reset();
    this.form.get('motDePasse')?.setValidators([Validators.required, Validators.minLength(8)]);
    this.form.get('motDePasse')?.updateValueAndValidity();
    new bootstrap.Modal(document.getElementById('enseignantModal')).show();
  }

  openEditModal(e: any): void {
    this.editingId = e.id;
    this.errorMessage = '';
    this.form.get('motDePasse')?.clearValidators();
    this.form.get('motDePasse')?.updateValueAndValidity();
    this.form.patchValue({
      nom: e.nom, prenom: e.prenom, email: e.email,
      telephone: e.telephone, specialite: e.specialite,
      matricule: e.matricule, motDePasse: ''
      // grade supprimé
    });
    new bootstrap.Modal(document.getElementById('enseignantModal')).show();
  }

  closeModal(): void {
    const el = document.getElementById('enseignantModal');
    const modal = bootstrap.Modal.getInstance(el);
    if (modal) modal.hide();
  }

  onSubmit(): void {
    if (this.form.invalid) return;
    this.saving = true;
    this.errorMessage = '';
    const data = { ...this.form.value };
    if (this.editingId && !data.motDePasse) delete data.motDePasse;

    const obs = this.editingId
      ? this.enseignantService.update(this.editingId, data)
      : this.enseignantService.create(data);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editingId) {
          const idx = this.enseignants.findIndex(e => e.id === this.editingId);
          if (idx !== -1) this.enseignants[idx] = result;
          this.enseignants = [...this.enseignants];
        } else {
          this.enseignants = [result, ...this.enseignants];
        }
        this.closeModal();
        this.successMessage = this.editingId
          ? 'Enseignant modifié avec succès'
          : 'Enseignant ajouté avec succès';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err.error?.message || 'Une erreur est survenue';
      }
    });
  }

  // ── Suppression ───────────────────────────────────────────────────────────
  confirmDelete(id: number): void {
    this.confirmDialogService
      .confirmDelete('Supprimer cet enseignant ? Cette action est irréversible.')
      .then(confirmed => {
        if (!confirmed) return;
        this.enseignantService.delete(id).subscribe({
          next: () => {
            this.enseignants = this.enseignants.filter(e => e.id !== id);
            this.toastService.success('Enseignant supprimé avec succès');
          },
          error: (err) => {
            const msg = err.error?.message || 'Erreur lors de la suppression';
            this.toastService.error(msg);
            this.errorMessage = msg;
          }
        });
      });
  }

  // ── Statut ────────────────────────────────────────────────────────────────
  toggleStatus(e: any): void {
    this.enseignantService.toggleStatus(e.id, !e.active).subscribe({
      next: (updated) => {
        const idx = this.enseignants.findIndex(x => x.id === e.id);
        if (idx !== -1) {
          this.enseignants[idx] = updated;
          this.enseignants = [...this.enseignants];
        }
      },
      error: (err) => {
        this.errorMessage = err.error?.message || 'Erreur lors du changement de statut';
      }
    });
  }

  // ── Helpers classes ───────────────────────────────────────────────────────
  getTeacherClassCount(teacherId: number): number {
    return this.classes.filter(c =>
      c.enseignants?.some((e: any) => e.id === teacherId)
    ).length;
  }

  getTeacherClassNames(teacherId: number): string {
    return this.classes
      .filter(c => c.enseignants?.some((e: any) => e.id === teacherId))
      .map(c => c.nom)
      .join(', ');
  }

  // ── Modal affectation multiple ────────────────────────────────────────────
  openAffecterClasseModal(enseignant: any): void {
    this.selectedTeacherForClasse = enseignant;
    // Pré-cocher les classes déjà affectées à cet enseignant
    this.selectedClasseIds = this.classes
      .filter(c => c.enseignants?.some((e: any) => e.id === enseignant.id))
      .map(c => c.id);
    this.errorMessage = '';
    new bootstrap.Modal(document.getElementById('affecterClasseModal')).show();
  }

  toggleClasseSelection(classeId: number): void {
    const idx = this.selectedClasseIds.indexOf(classeId);
    if (idx === -1) {
      this.selectedClasseIds = [...this.selectedClasseIds, classeId];
    } else {
      this.selectedClasseIds = this.selectedClasseIds.filter(id => id !== classeId);
    }
  }

  isClasseSelected(classeId: number): boolean {
    return this.selectedClasseIds.includes(classeId);
  }

  // Sélectionner / désélectionner tout
  selectAllClasses(): void {
    this.selectedClasseIds = this.classes.map(c => c.id);
  }

  deselectAllClasses(): void {
    this.selectedClasseIds = [];
  }

  confirmerAffectationClasse(): void {
    if (!this.selectedTeacherForClasse?.id) return;
    this.assigningClasse = true;
    this.errorMessage = '';

    const enseignantId = this.selectedTeacherForClasse.id;

    // Classes déjà affectées à cet enseignant avant modification
    const classesDejaAffectees = this.classes
      .filter(c => c.enseignants?.some((e: any) => e.id === enseignantId))
      .map(c => c.id as number);

    // Classes à affecter (cochées mais pas encore affectées)
    const aAffecter = this.selectedClasseIds.filter(
      id => !classesDejaAffectees.includes(id)
    );

    // Classes à retirer (étaient affectées mais maintenant décochées)
    const aRetirer = classesDejaAffectees.filter(
      id => !this.selectedClasseIds.includes(id)
    );

    const calls: Promise<any>[] = [
      ...aAffecter.map(classeId =>
        this.classeService.assignTeacher(classeId, enseignantId).toPromise()
      ),
      ...aRetirer.map(classeId =>
        this.classeService.removeTeacher(classeId, enseignantId).toPromise()
      )
    ];

    if (calls.length === 0) {
      this.assigningClasse = false;
      bootstrap.Modal.getInstance(document.getElementById('affecterClasseModal'))?.hide();
      return;
    }

    Promise.all(calls)
      .then(() => {
        this.assigningClasse = false;
        bootstrap.Modal.getInstance(document.getElementById('affecterClasseModal'))?.hide();
        this.loadClasses();
        this.loadEnseignants(this.searchTerm || undefined);
        const nb = this.selectedClasseIds.length;
        const nom = `${this.selectedTeacherForClasse.nom} ${this.selectedTeacherForClasse.prenom}`;
        if (nb === 0) {
          this.successMessage = `Toutes les classes retirées de ${nom}`;
        } else {
          this.successMessage = `${nb} classe${nb > 1 ? 's affectées' : ' affectée'} à ${nom}`;
        }
        setTimeout(() => this.successMessage = '', 3500);
      })
      .catch(err => {
        this.assigningClasse = false;
        this.errorMessage = err?.error?.message || "Erreur lors de l'affectation";
      });
  }
}
