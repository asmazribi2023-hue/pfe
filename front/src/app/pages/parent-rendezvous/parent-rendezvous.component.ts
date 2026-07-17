import { Component, OnInit } from '@angular/core';
import { Location } from '@angular/common';
import { RendezVousDTO, RendezVousService } from '../../services/rendez-vous.service';
import { EnseignantService } from '../../services/enseignant.service';
import { ToastService } from '../../services/toast.service';
import { ConfirmDialogService } from '../../services/confirm-dialog.service';

@Component({
  selector: 'app-parent-rendezvous',
  templateUrl: './parent-rendezvous.component.html',
  styleUrls: ['./parent-rendezvous.component.css']
})
export class ParentRendezVousComponent implements OnInit {

  rendezVous: RendezVousDTO[] = [];
  enseignants: any[] = [];

  // Modal
  showModal   = false;
  modalTitle  = '';
  saving      = false;
  errorMsg    = '';

  // Mode : 'create' | 'edit'
  mode: 'create' | 'edit' = 'create';
  editingId: number | null = null;

  form = {
    enseignantId: null as number | null,
    date: '',
    heure: ''
  };

  minDate = new Date().toISOString().substring(0, 10);

  constructor(
    private rdvService: RendezVousService,
    private enseignantService: EnseignantService,
    private toastService: ToastService,
    private confirmService: ConfirmDialogService,
    private location: Location
  ) {}

  ngOnInit(): void {
    this.load();
    this.enseignantService.getAll().subscribe({
      next: d => this.enseignants = (d || []).filter((e: any) => e.active !== false),
      error: () => {}
    });
  }

  goBack(): void { this.location.back(); }

  load(): void {
    this.rdvService.getAll().subscribe({
      next: data => {
        this.rendezVous = (data || []).sort((a, b) => {
          const order = { EN_ATTENTE: 0, REFUSE: 1, CONFIRME: 2 };
          const diff = (order[a.statut] ?? 3) - (order[b.statut] ?? 3);
          if (diff !== 0) return diff;
          return `${b.date} ${b.heure}`.localeCompare(`${a.date} ${a.heure}`);
        });
      },
      error: () => this.toastService.error('Impossible de charger les rendez-vous')
    });
  }

  // ── Ouvrir modal création ──────────────────────────────────────────────────
  openCreate(): void {
    this.mode       = 'create';
    this.editingId  = null;
    this.modalTitle = 'Nouveau rendez-vous';
    this.errorMsg   = '';
    this.form       = { enseignantId: null, date: '', heure: '' };
    this.showModal  = true;
  }

  // ── Ouvrir modal modification (si REFUSE) ─────────────────────────────────
  openEdit(rv: RendezVousDTO): void {
    this.mode       = 'edit';
    this.editingId  = rv.id;
    this.modalTitle = 'Modifier le rendez-vous';
    this.errorMsg   = '';
    this.form = {
      enseignantId: rv.enseignant?.id ?? null,
      date:  rv.date,
      heure: rv.heure
    };
    this.showModal = true;
  }

  closeModal(): void { this.showModal = false; }

  // ── Enregistrer (créer ou modifier) ───────────────────────────────────────
  save(): void {
    if (!this.form.enseignantId || !this.form.date || !this.form.heure) {
      this.errorMsg = 'Tous les champs sont obligatoires.';
      return;
    }
    const sel = new Date(this.form.date); sel.setHours(0,0,0,0);
    const tod = new Date();               tod.setHours(0,0,0,0);
    if (sel < tod) {
      this.errorMsg = 'La date doit être aujourd\'hui ou dans le futur.';
      return;
    }

    this.saving   = true;
    this.errorMsg = '';

    if (this.mode === 'create') {
      this.rdvService.create({
        enseignantId: this.form.enseignantId,
        date:  this.form.date,
        heure: this.form.heure
      }).subscribe({
        next: () => {
          this.saving    = false;
          this.showModal = false;
          this.toastService.success('Demande envoyée avec succès');
          this.load();
        },
        error: err => {
          this.saving   = false;
          this.errorMsg = err.error?.message || 'Erreur lors de l\'envoi';
        }
      });
    } else {
      // Modifier via l'endpoint reschedule (remet en EN_ATTENTE)
      this.rdvService.reschedule(this.editingId!, this.form.date, this.form.heure).subscribe({
        next: () => {
          this.saving    = false;
          this.showModal = false;
          this.toastService.success('Rendez-vous modifié — nouvelle demande envoyée');
          this.load();
        },
        error: err => {
          this.saving   = false;
          this.errorMsg = err.error?.message || 'Erreur lors de la modification';
        }
      });
    }
  }

  // ── Supprimer (seulement EN_ATTENTE) ──────────────────────────────────────
  async cancel(rv: RendezVousDTO): Promise<void> {
    if (rv.statut !== 'EN_ATTENTE') return;
    if (!(await this.confirmService.confirmDelete('Annuler cette demande de rendez-vous ?'))) return;
    this.rdvService.delete(rv.id).subscribe({
      next: () => { this.toastService.success('Demande annulée'); this.load(); },
      error: err => this.toastService.error(err.error?.message || 'Erreur')
    });
  }

  // ── Helpers ───────────────────────────────────────────────────────────────
  statutLabel(s: string): string {
    return { EN_ATTENTE: 'En attente', CONFIRME: 'Confirmé', REFUSE: 'Refusé' }[s] ?? s;
  }

  statutClass(s: string): string {
    return { EN_ATTENTE: 'badge-attente', CONFIRME: 'badge-confirme', REFUSE: 'badge-refuse' }[s] ?? '';
  }
}
