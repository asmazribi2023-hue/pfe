import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { ParentService } from '../../../services/parent.service';
import { ToastService } from '../../../services/toast.service';
import { ConfirmDialogService } from '../../../services/confirm-dialog.service';
import { NavigationStateService } from '../../../services/navigation-state.service';

declare var bootstrap: any;

@Component({
  selector: 'app-parent',
  templateUrl: './parent.component.html',
  styleUrls: ['./parent.component.css']
})
export class ParentComponent implements OnInit {
  parents: any[] = [];
  form: FormGroup;
  editingId: number | null = null;
  loading = false;
  saving = false;
  errorMessage = '';
  successMessage = '';
  searchTerm = '';
  private searchSubject = new Subject<string>();

  constructor(
    private fb: FormBuilder,
    private parentService: ParentService,
    private toastService: ToastService,
    private confirmDialogService: ConfirmDialogService,
    private navState: NavigationStateService
  ) {
    this.form = this.fb.group({
      nom: ['', Validators.required],
      prenom: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      telephone: [''],
      motDePasse: ['']
    });
  }

  ngOnInit(): void {
    this.loadParents();
    this.searchSubject.pipe(debounceTime(300), distinctUntilChanged())
      .subscribe(term => this.loadParents(term));

    // Pré-remplissage depuis un message de contact
    const prefill = this.navState.getPrefillParent();
    if (prefill) {
      setTimeout(() => {
        this.editingId = null;
        this.errorMessage = '';
        this.form.reset();
        this.form.get('motDePasse')?.setValidators([Validators.required, Validators.minLength(8)]);
        this.form.get('motDePasse')?.updateValueAndValidity();
        this.form.patchValue({
          nom:       prefill.nom,
          prenom:    prefill.prenom,
          email:     prefill.email,
          telephone: prefill.telephone || ''
        });
        new bootstrap.Modal(document.getElementById('parentModal')).show();
      }, 300);
    }
  }

  loadParents(search?: string): void {
    this.loading = true;
    this.parentService.getAll(search).subscribe({
      next: (data) => { this.parents = data; this.loading = false; },
      error: () => { this.loading = false; }
    });
  }

  onSearch(term: string): void {
    this.searchSubject.next(term);
  }

  openAddModal(): void {
    this.editingId = null;
    this.errorMessage = '';
    this.form.reset();
    this.form.get('motDePasse')?.setValidators([Validators.required, Validators.minLength(8)]);
    this.form.get('motDePasse')?.updateValueAndValidity();
    new bootstrap.Modal(document.getElementById('parentModal')).show();
  }

  openEditModal(p: any): void {
    this.editingId = p.id;
    this.errorMessage = '';
    this.form.get('motDePasse')?.clearValidators();
    this.form.get('motDePasse')?.updateValueAndValidity();
    this.form.patchValue({
      nom: p.nom, prenom: p.prenom, email: p.email,
      telephone: p.telephone, motDePasse: ''
    });
    new bootstrap.Modal(document.getElementById('parentModal')).show();
  }

  closeModal(): void {
    const el = document.getElementById('parentModal');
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
      ? this.parentService.update(this.editingId, data)
      : this.parentService.create(data);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editingId) {
          const idx = this.parents.findIndex(p => p.id === this.editingId);
          if (idx !== -1) this.parents[idx] = result;
          this.parents = [...this.parents];
        } else {
          this.parents = [result, ...this.parents];
        }
        this.closeModal();
        this.successMessage = this.editingId ? 'Parent modifié avec succès' : 'Parent ajouté avec succès';
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err.error?.message || 'Une erreur est survenue';
      }
    });
  }

  confirmDelete(id: number): void {
    this.confirmDialogService.confirmDelete('Supprimer ce parent ? Cette action est irréversible.').then(confirmed => {
      if (!confirmed) return;
      this.parentService.delete(id).subscribe({
        next: () => {
          this.parents = this.parents.filter(p => p.id !== id);
          this.toastService.success('Parent supprimé avec succès');
        },
        error: (err) => {
          const msg = err.error?.message || 'Erreur lors de la suppression';
          this.toastService.error(msg);
          this.errorMessage = msg;
        }
      });
    });
  }

  toggleStatus(p: any): void {
    this.parentService.toggleStatus(p.id, !p.active).subscribe({
      next: (updated) => {
        const idx = this.parents.findIndex(x => x.id === p.id);
        if (idx !== -1) {
          this.parents[idx] = updated;
          this.parents = [...this.parents];
        }
      }
    });
  }
}
