import { Component, OnInit } from '@angular/core';
import { Location } from '@angular/common';
import { AnnonceDTO, AnnonceService } from '../../services/annonce.service';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';
import { ConfirmDialogService } from '../../services/confirm-dialog.service';

@Component({
  selector: 'app-annonces',
  templateUrl: './annonces.component.html',
  styleUrls: ['./annonces.component.css']
})
export class AnnoncesComponent implements OnInit {
  annonces: AnnonceDTO[] = [];
  loading = false;
  composing = false;
  selectedAnnonce: AnnonceDTO | null = null;
  editingId: number | null = null;
  searchTerm = '';
  form = { titre: '', contenu: '', audience: 'ENSEIGNANT' as 'ENSEIGNANT' | 'PARENT', classeId: null as number | null };

  get filteredAnnonces(): AnnonceDTO[] {
    if (!this.searchTerm.trim()) return this.annonces;
    const t = this.searchTerm.toLowerCase();
    return this.annonces.filter(a =>
      a.titre?.toLowerCase().includes(t) ||
      a.contenu?.toLowerCase().includes(t)
    );
  }

  getAudienceClass(audience: string): string {
    return audience === 'PARENT' ? 'class' : 'school';
  }

  getAudienceLabel(audience: string): string {
    return audience === 'PARENT' ? 'Parents' : 'Enseignants';
  }

  constructor(
    private annonceService: AnnonceService,
    public authService: AuthService,
    private toastService: ToastService,
    private confirmDialogService: ConfirmDialogService,
    private location: Location
  ) {}

  goBack(): void {
    this.location.back();
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.annonceService.getAll().subscribe({
      next: data => {
        this.annonces = data || [];
        this.loading = false;
      },
      error: () => {
        this.toastService.error('Impossible de charger les annonces');
        this.loading = false;
      }
    });
  }

  canPublish(): boolean {
    return this.authService.isAdmin();
  }

  canEdit(a: AnnonceDTO): boolean {
    if (this.authService.isAdmin()) return true;
    return (a.auteur?.id || 0) === this.authService.getUserId();
  }

  openCreate(): void {
    this.editingId = null;
    this.form = {
      titre: '',
      contenu: '',
      audience: 'ENSEIGNANT',
      classeId: null
    };
    this.selectedAnnonce = null;
    this.composing = true;
  }

  openEdit(a: AnnonceDTO): void {
    this.editingId = a.id;
    this.form = {
      titre: a.titre,
      contenu: a.contenu,
      audience: a.audience,
      classeId: a.classe?.id ?? null
    };
    this.composing = true;
  }

  selectAnnonce(a: AnnonceDTO): void {
    this.selectedAnnonce = a;
    this.composing = false;
  }

  cancelCompose(): void {
    this.composing = false;
  }

  save(): void {
    if (!this.form.titre.trim() || !this.form.contenu.trim()) {
      this.toastService.error('Titre et contenu sont obligatoires');
      return;
    }
    const payload = {
      titre: this.form.titre.trim(),
      contenu: this.form.contenu.trim(),
      audience: this.form.audience,
      classeId: null
    };

    const req = this.editingId
      ? this.annonceService.update(this.editingId, payload)
      : this.annonceService.create(payload);

    req.subscribe({
      next: () => {
        this.toastService.success(this.editingId ? 'Annonce modifiée' : 'Annonce publiée');
        this.composing = false;
        this.selectedAnnonce = null;
        this.load();
      },
      error: (err) => this.toastService.error(err.error?.message || 'Erreur')
    });
  }

  async remove(id: number): Promise<void> {
    if (!(await this.confirmDialogService.confirmDelete('Supprimer cette annonce ?'))) return;
    this.annonceService.delete(id).subscribe({
      next: () => {
        this.toastService.success('Annonce supprimée');
        if (this.selectedAnnonce?.id === id) this.selectedAnnonce = null;
        this.load();
      },
      error: (err) => this.toastService.error(err.error?.message || 'Erreur de suppression')
    });
  }
}
