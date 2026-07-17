import { Component, OnInit } from '@angular/core';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { EleveService } from '../../../services/eleve.service';
import { ClasseService } from '../../../services/classe.service';
import { ParentService } from '../../../services/parent.service';
import { NoteService } from '../../../services/note.service';
import { ToastService } from '../../../services/toast.service';
import { ConfirmDialogService } from '../../../services/confirm-dialog.service';

declare var bootstrap: any;

@Component({
  selector: 'app-eleve',
  templateUrl: './eleve.component.html',
  styleUrls: ['./eleve.component.css']
})
export class EleveComponent implements OnInit {
  eleves: any[] = [];
  classes: any[] = [];
  parents: any[] = [];

  currentEleve: any = {};
  editing = false;
  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';
  importMessage = '';
  downloadingBulletinId: number | null = null;

  searchTerm = '';
  filterClasseId: number | null = null;
  private searchSubject = new Subject<string>();

  constructor(
    private eleveService: EleveService,
    private classeService: ClasseService,
    private parentService: ParentService,
    private noteService: NoteService,
    private toastService: ToastService,
    private confirmDialogService: ConfirmDialogService
  ) {}

  ngOnInit(): void {
    this.loadAll();
    this.loadClasses();
    this.loadParents();
    this.searchSubject.pipe(debounceTime(300), distinctUntilChanged())
      .subscribe(() => this.loadAll());
  }

  loadAll(): void {
    this.loading = true;
    this.eleveService.getAllEleves(
      this.searchTerm || undefined,
      this.filterClasseId || undefined
    ).subscribe({
      next: (data) => { this.eleves = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  loadClasses(): void {
    this.classeService.getAll().subscribe({
      next: (data) => this.classes = data,
      error: () => {}
    });
  }

  loadParents(): void {
    this.parentService.getAll().subscribe({
      next: (data) => this.parents = data,
      error: () => {}
    });
  }

  onSearch(): void {
    this.searchSubject.next(this.searchTerm);
  }

  onFilterClasse(): void {
    this.loadAll();
  }

  openAdd(): void {
    this.editing = false;
    this.errorMessage = '';
    this.currentEleve = { nom: '', prenom: '', dateNaissance: '', sexe: '', adresse: '', classeId: null, parentIds: [] };
    new bootstrap.Modal(document.getElementById('eleveModal')).show();
  }

  openEdit(e: any): void {
    this.editing = true;
    this.errorMessage = '';
    this.currentEleve = {
      id: e.id,
      nom: e.nom,
      prenom: e.prenom,
      dateNaissance: e.dateNaissance,
      sexe: e.sexe,
      adresse: e.adresse,
      classeId: e.classe?.id || null,
      parentIds: (e.parents || []).map((p: any) => p.id)
    };
    new bootstrap.Modal(document.getElementById('eleveModal')).show();
  }

  closeModal(): void {
    const el = document.getElementById('eleveModal');
    bootstrap.Modal.getInstance(el)?.hide();
  }

  save(): void {
    if (!this.currentEleve.nom || !this.currentEleve.prenom) {
      this.errorMessage = 'Nom et prénom sont obligatoires';
      return;
    }
    if (!this.currentEleve.classeId) {
      this.errorMessage = 'La classe est obligatoire pour permettre les notes et absences.';
      return;
    }
    this.saving = true;
    this.errorMessage = '';

    const payload = {
      nom: this.currentEleve.nom,
      prenom: this.currentEleve.prenom,
      dateNaissance: this.currentEleve.dateNaissance || null,
      sexe: this.currentEleve.sexe,
      adresse: this.currentEleve.adresse,
      classeId: this.currentEleve.classeId || null,
      parentIds: this.currentEleve.parentIds || []
    };

    const obs = this.editing
      ? this.eleveService.update(this.currentEleve.id, payload)
      : this.eleveService.create(payload);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editing) {
          const idx = this.eleves.findIndex(e => e.id === this.currentEleve.id);
          if (idx !== -1) this.eleves[idx] = result;
          this.eleves = [...this.eleves];
        } else {
          this.eleves = [result, ...this.eleves];
        }
        this.closeModal();
        this.successMessage = this.editing ? 'Élève modifié' : 'Élève ajouté';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err.error?.message || 'Une erreur est survenue';
      }
    });
  }

  confirmDelete(id: number): void {
    this.confirmDialogService.confirmDelete('Supprimer cet élève ? Cette action est irréversible.').then(confirmed => {
      if (!confirmed) return;
      this.eleveService.delete(id).subscribe({
        next: () => {
          this.eleves = this.eleves.filter(e => e.id !== id);
          this.toastService.success('Élève supprimé avec succès');
        },
        error: (err) => {
          const msg = err.error?.message || 'Erreur lors de la suppression';
          this.toastService.error(msg);
          this.errorMessage = msg;
        }
      });
    });
  }

  downloadBulletin(eleve: any): void {
    if (!eleve?.id) return;
    this.downloadingBulletinId = eleve.id;
    this.noteService.getBulletin(eleve.id).subscribe({
      next: (blob) => {
        this.downloadingBulletinId = null;
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `bulletin_${eleve.nom}_${eleve.prenom}.pdf`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
        this.toastService.success(`Bulletin de ${eleve.nom} ${eleve.prenom} téléchargé`);
      },
      error: (err) => {
        this.downloadingBulletinId = null;
        const msg = err.status === 404
          ? 'Aucun bulletin disponible pour cet élève'
          : (err.error?.message || 'Erreur lors du téléchargement du bulletin');
        this.toastService.error(msg);
      }
    });
  }

  onImportFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files?.length) return;
    const file = input.files[0];
    this.importMessage = 'Importation en cours...';
    this.eleveService.importEleves(file).subscribe({
      next: (result) => {
        this.importMessage = `✅ ${result.imported} élève(s) importé(s)`;
        if (result.errors?.length) {
          this.importMessage += ` — ${result.errors.length} erreur(s): ${result.errors.slice(0, 3).join(', ')}`;
        }
        this.loadAll();
        input.value = '';
      },
      error: (err) => {
        this.importMessage = '❌ Erreur: ' + (err.error?.message || 'Import échoué');
        input.value = '';
      }
    });
  }

  isParentSelected(parentId: number): boolean {
    return (this.currentEleve.parentIds || []).includes(parentId);
  }

  toggleParent(parentId: number, checked: boolean): void {
    if (!this.currentEleve.parentIds) this.currentEleve.parentIds = [];
    if (checked) {
      if (!this.currentEleve.parentIds.includes(parentId)) {
        this.currentEleve.parentIds.push(parentId);
      }
    } else {
      this.currentEleve.parentIds = this.currentEleve.parentIds.filter((id: number) => id !== parentId);
    }
  }
}
