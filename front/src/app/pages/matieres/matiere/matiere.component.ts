import { Component, OnInit } from '@angular/core';
import { MatiereService } from '../../../services/matiere.service';

declare var bootstrap: any;

@Component({
  selector: 'app-matiere',
  templateUrl: './matiere.component.html',
  styleUrls: ['./matiere.component.css']
})
export class MatiereComponent implements OnInit {
  matieres: any[] = [];
  currentMatiere: any = { nom: '' };
  editing = false;
  editingId: number | null = null;
  loading = false;
  saving = false;
  deleting = false;
  errorMessage = '';
  successMessage = '';
  deleteError = '';
  showDeleteModal = false;
  deleteTargetId: number | null = null;

  constructor(private matiereService: MatiereService) {}

  ngOnInit(): void {
    this.loadMatieres();
  }

  loadMatieres(): void {
    this.loading = true;
    this.matiereService.getAll().subscribe({
      next: (data) => { this.matieres = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  openAdd(): void {
    this.editing = false;
    this.editingId = null;
    this.errorMessage = '';
    this.currentMatiere = { nom: '' };
    new bootstrap.Modal(document.getElementById('matiereModal')).show();
  }

  openEdit(m: any): void {
    this.editing = true;
    this.editingId = m.id;
    this.errorMessage = '';
    this.currentMatiere = { nom: m.nom };
    new bootstrap.Modal(document.getElementById('matiereModal')).show();
  }

  closeModal(): void {
    bootstrap.Modal.getInstance(document.getElementById('matiereModal'))?.hide();
  }

  save(): void {
    if (!this.currentMatiere.nom) { this.errorMessage = 'Le nom est obligatoire'; return; }
    this.saving = true;
    this.errorMessage = '';
    const obs = this.editing
      ? this.matiereService.update(this.editingId!, this.currentMatiere)
      : this.matiereService.create(this.currentMatiere);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editing) {
          const idx = this.matieres.findIndex(m => m.id === this.editingId);
          if (idx !== -1) this.matieres[idx] = result;
          this.matieres = [...this.matieres];
        } else {
          this.matieres = [result, ...this.matieres];
        }
        this.closeModal();
        this.successMessage = this.editing ? 'Matière modifiée' : 'Matière ajoutée';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => { this.saving = false; this.errorMessage = err.error?.message || 'Erreur'; }
    });
  }

  // ✅ Ouvre la modale de confirmation au lieu de confirm()
  confirmDelete(id: number): void {
    this.deleteTargetId = id;
    this.deleteError = '';
    this.showDeleteModal = true;
    new bootstrap.Modal(document.getElementById('deleteModal')).show();
  }

  closeDeleteModal(): void {
    this.deleteTargetId = null;
    this.showDeleteModal = false;
    bootstrap.Modal.getInstance(document.getElementById('deleteModal'))?.hide();
  }

  // ✅ Appelé quand l'utilisateur confirme dans la modale
  deleteConfirmed(): void {
    if (this.deleteTargetId === null) return;
    this.deleting = true;
    this.deleteError = '';
    this.matiereService.delete(this.deleteTargetId).subscribe({
      next: () => {
        this.matieres = this.matieres.filter(m => m.id !== this.deleteTargetId);
        this.deleting = false;
        this.closeDeleteModal();
        this.successMessage = 'Matière supprimée';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.deleting = false;
        this.deleteError = err.error?.message || 'Erreur lors de la suppression';
      }
    });
  }
}
