import { Component, OnInit } from '@angular/core';
import { RendezVousDTO, RendezVousService } from '../../services/rendez-vous.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-rendez-vous-admin',
  templateUrl: './rendez-vous-admin.component.html',
  styleUrls: ['./rendez-vous-admin.component.css']
})
export class RendezVousAdminComponent implements OnInit {

  rendezVous: RendezVousDTO[] = [];
  loading = false;

  filterStatut: 'TOUS' | 'EN_ATTENTE' | 'CONFIRME' | 'REFUSE' = 'TOUS';

  showEditModal = false;
  editingRv: RendezVousDTO | null = null;
  editForm = { date: '', heure: '' };
  editSaving = false;
  editError  = '';
  minDate    = new Date().toISOString().substring(0, 10);

  constructor(
    private rdvService: RendezVousService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.rdvService.getAll().subscribe({
      next: data => {
        this.rendezVous = (data || []).sort((a, b) => {
          const order = { EN_ATTENTE: 0, REFUSE: 1, CONFIRME: 2 };
          const diff = (order[a.statut] ?? 3) - (order[b.statut] ?? 3);
          if (diff !== 0) return diff;
          return `${a.date} ${a.heure}`.localeCompare(`${b.date} ${b.heure}`);
        });
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.toastService.error('Impossible de charger les rendez-vous');
      }
    });
  }

  get filtered(): RendezVousDTO[] {
    if (this.filterStatut === 'TOUS') return this.rendezVous;
    return this.rendezVous.filter(r => r.statut === this.filterStatut);
  }

  get countAttente(): number {
    return this.rendezVous.filter(r => r.statut === 'EN_ATTENTE').length;
  }

  // ── Confirmer / Refuser ───────────────────────────────────────────────────
  updateStatus(rv: RendezVousDTO, statut: 'CONFIRME' | 'REFUSE'): void {
    this.rdvService.updateStatus(rv.id, statut).subscribe({
      next: () => {
        this.toastService.success(statut === 'CONFIRME' ? 'Rendez-vous confirmé' : 'Rendez-vous refusé');
        this.load();
      },
      error: err => this.toastService.error(err.error?.message || 'Erreur')
    });
  }

  // ── Supprimer ─────────────────────────────────────────────────────────────
  deleteRv(rv: RendezVousDTO): void {
    if (!window.confirm('Supprimer ce rendez-vous ?')) return;
    this.rdvService.delete(rv.id).subscribe({
      next: () => { this.toastService.success('Rendez-vous supprimé'); this.load(); },
      error: err => this.toastService.error(err.error?.message || 'Erreur lors de la suppression')
    });
  }

  // ── Modifier date/heure ───────────────────────────────────────────────────
  openEdit(rv: RendezVousDTO): void {
    this.editingRv  = rv;
    this.editForm   = { date: rv.date, heure: rv.heure };
    this.editError  = '';
    this.showEditModal = true;
  }

  closeEdit(): void { this.showEditModal = false; this.editingRv = null; }

  saveEdit(): void {
    if (!this.editForm.date || !this.editForm.heure) {
      this.editError = 'Date et heure obligatoires.'; return;
    }
    const sel = new Date(this.editForm.date); sel.setHours(0,0,0,0);
    const tod = new Date();                   tod.setHours(0,0,0,0);
    if (sel < tod) {
      this.editError = 'La date doit être dans le futur.'; return;
    }

    this.editSaving = true;
    this.editError  = '';

    this.rdvService.reschedule(
      this.editingRv!.id,
      this.editForm.date,
      this.editForm.heure
    ).subscribe({
      next: () => {
        this.editSaving    = false;
        this.showEditModal = false;
        this.toastService.success('Rendez-vous modifié — remis en attente');
        this.load();
      },
      error: err => {
        this.editSaving = false;
        this.editError  = err.error?.message || 'Erreur lors de la modification';
      }
    });
  }

  // ── Helpers ───────────────────────────────────────────────────────────────
  countByStatut(s: string): number {
    return this.rendezVous.filter(r => r.statut === s).length;
  }

  statutLabel(s: string): string {
    return { EN_ATTENTE: 'En attente', CONFIRME: 'Confirmé', REFUSE: 'Refusé' }[s] ?? s;
  }

  statutClass(s: string): string {
    return { EN_ATTENTE: 'badge-attente', CONFIRME: 'badge-confirme', REFUSE: 'badge-refuse' }[s] ?? '';
  }
}
