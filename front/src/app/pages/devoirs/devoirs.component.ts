import { Component, OnInit } from '@angular/core';
import { DevoirService } from '../../services/devoir.service';
import { ClasseService } from '../../services/classe.service';
import { MatiereService } from '../../services/matiere.service';
import { AuthService } from '../../services/auth.service';
import { EmploiTempsService } from '../../services/emploi-temps.service';

declare var bootstrap: any;

@Component({
  selector: 'app-devoirs',
  templateUrl: './devoirs.component.html',
  styleUrls: ['./devoirs.component.css']
})
export class DevoirsComponent implements OnInit {

  devoirs: any[] = [];
  allDevoirs: any[] = [];
  classes: any[] = [];
  matieres: any[] = [];

  currentUserId = 0;
  teacherClassIds = new Set<number>();
  teacherMatiereIds = new Set<number>();

  currentDevoir: any = {};
  editingId: number | null = null;
  selectedFile: File | null = null;
  pendingDeleteId: number | null = null;

  loading  = false;
  saving   = false;
  errorMessage   = '';
  successMessage = '';

  constructor(
    private devoirService: DevoirService,
    private classeService: ClasseService,
    private matiereService: MatiereService,
    private emploiService: EmploiTempsService,
    public  authService: AuthService
  ) {}

  ngOnInit(): void {
    this.currentUserId = this.authService.getUserId();
    this.loadDevoirs();
    this.loadClasses();
    this.loadMatieresData();
  }

  loadDevoirs(): void {
    this.loading = true;
    this.devoirService.getAll().subscribe({
      next: (data) => {
        this.allDevoirs = data || [];
        this.applyDevoirsFilter();
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  loadClasses(): void {
    this.classeService.getAll().subscribe({
      next: (data) => {
        const allClasses = data || [];
        this.classes = this.authService.isEnseignant()
          ? allClasses.filter((c: any) =>
              c.enseignants?.some((e: any) => e.id === this.currentUserId)
              || c.enseignantPrincipal?.id === this.currentUserId
            )
          : allClasses;
        this.teacherClassIds = new Set(
          this.classes
            .map((c: any) => c?.id)
            .filter((id: number | undefined): id is number => !!id)
        );
        this.applyDevoirsFilter();
      }
    });
  }

  openAdd(): void {
    if (!(this.authService.isAdmin() || this.authService.isEnseignant())) return;
    this.editingId    = null;
    this.selectedFile = null;
    this.errorMessage = '';
    this.currentDevoir = {
      titre: '', description: '', dateRemise: '',
      classeId: null, matiereId: null
    };
    this.openModal();
  }

  openEdit(d: any): void {
    if (!this.canManageDevoir(d)) return;
    this.editingId    = d.id;
    this.selectedFile = null;
    this.errorMessage = '';
    this.currentDevoir = {
      titre:       d.titre,
      description: d.description,
      dateRemise:  d.dateRemise,
      classeId:    d.classe?.id  ?? null,
      matiereId:   d.matiere?.id ?? null
    };
    this.openModal();
  }

  closeModal(): void {
    this.getModalInstance('devoirModal')?.hide();
  }

  onFileChange(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files?.[0] || null;
  }

  save(): void {
    if (!this.currentDevoir.titre?.trim()) {
      this.errorMessage = 'Le titre est obligatoire';
      return;
    }

    this.saving       = true;
    this.errorMessage = '';

    const fd = new FormData();
    fd.append('titre', this.currentDevoir.titre.trim());
    if (this.currentDevoir.description) fd.append('description', this.currentDevoir.description);
    if (this.currentDevoir.dateRemise)  fd.append('dateRemise',  this.currentDevoir.dateRemise);
    if (this.currentDevoir.classeId)    fd.append('classeId',    this.currentDevoir.classeId.toString());
    if (this.currentDevoir.matiereId)   fd.append('matiereId',   this.currentDevoir.matiereId.toString());
    if (this.selectedFile)              fd.append('fichier',     this.selectedFile);

    const obs = this.editingId
      ? this.devoirService.update(this.editingId, fd)
      : this.devoirService.create(fd);

    obs.subscribe({
      next: (result) => {
        this.saving = false;
        if (this.editingId) {
          const idx = this.devoirs.findIndex(d => d.id === this.editingId);
          if (idx !== -1) this.devoirs[idx] = result;
          this.devoirs = [...this.devoirs];
        } else {
          this.devoirs = [result, ...this.devoirs];
        }
        this.closeModal();
        this.showSuccess('Devoir enregistré avec succès');
      },
      error: (err) => {
        this.saving       = false;
        this.errorMessage = err?.error?.message || 'Une erreur est survenue';
      }
    });
  }

  // ── Suppression avec modale ──────────────────────────────────────────────

  confirmDelete(id: number): void {
    const devoir = this.devoirs.find(d => d.id === id);
    if (!this.canManageDevoir(devoir)) return;
    this.pendingDeleteId = id;
    this.getModalInstance('confirmDeleteDevoirModal')?.show();
  }

  executeDelete(): void {
    this.getModalInstance('confirmDeleteDevoirModal')?.hide();
    if (this.pendingDeleteId == null) return;

    const idToDelete = this.pendingDeleteId;
    this.pendingDeleteId = null;

    this.devoirService.delete(idToDelete).subscribe({
      next: () => {
        this.devoirs = this.devoirs.filter(d => d.id !== idToDelete);
        this.showSuccess('Devoir supprimé avec succès');
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de la suppression';
      }
    });
  }

  cancelDelete(): void {
    this.pendingDeleteId = null;
    this.getModalInstance('confirmDeleteDevoirModal')?.hide();
  }

  // ────────────────────────────────────────────────────────────────────────

  openFile(devoir: any): void {
    if (!devoir?.fichierUrl) {
      this.errorMessage = 'Aucun fichier attaché à ce devoir.';
      return;
    }
    const fichierUrl = devoir.fichierUrl as string;
    const fileName = fichierUrl.split('/').pop()
                     || fichierUrl.split('\\').pop()
                     || `devoir_${devoir.id}`;

    this.devoirService.downloadDevoirFile(devoir.id).subscribe({
      next: (blob) => {
        this.devoirService.triggerBrowserDownload(blob, fileName);
      },
      error: (err) => {
        console.error('[Devoir] Erreur téléchargement:', err.status);
        this.errorMessage = 'Erreur lors du téléchargement du fichier.';
      }
    });
  }

  canManageDevoir(d: any): boolean {
    if (!d) return false;
    if (this.authService.isAdmin()) return true;
    if (!this.authService.isEnseignant()) return false;

    const ownerId = d?.enseignant?.id;
    if (ownerId) return ownerId === this.currentUserId;

    const classId = d?.classe?.id;
    return !!classId && this.teacherClassIds.has(classId);
  }

  applyDevoirsFilter(): void {
    if (!this.authService.isEnseignant()) {
      this.devoirs = [...this.allDevoirs];
      return;
    }
    this.devoirs = this.allDevoirs.filter((d: any) => {
      const matiereId = d?.matiere?.id;
      return !!matiereId && this.teacherMatiereIds.has(matiereId);
    });
  }

  private showSuccess(msg: string): void {
    this.successMessage = msg;
    setTimeout(() => this.successMessage = '', 3000);
  }

  private openModal(): void {
    const modal = this.getModalInstance('devoirModal');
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

  private loadMatieresData(): void {
    if (!this.authService.isEnseignant()) {
      this.matiereService.getAll().subscribe({
        next: (d) => this.matieres = d || []
      });
      return;
    }

    this.emploiService.getByEnseignant(this.currentUserId).subscribe({
      next: (slots) => {
        const byId = new Map<number, any>();
        const matiereIds = new Set<number>();
        (slots || []).forEach((slot: any) => {
          const matiere = slot?.matiere;
          if (matiere?.id && !byId.has(matiere.id)) {
            byId.set(matiere.id, matiere);
          }
          if (matiere?.id) {
            matiereIds.add(matiere.id);
          }
        });
        this.matieres = Array.from(byId.values());
        this.teacherMatiereIds = matiereIds;
        this.applyDevoirsFilter();
      },
      error: () => {
        this.matieres = [];
        this.teacherMatiereIds = new Set<number>();
        this.applyDevoirsFilter();
      }
    });
  }
}
