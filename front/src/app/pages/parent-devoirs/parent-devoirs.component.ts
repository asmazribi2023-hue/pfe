import { Component, OnInit } from '@angular/core';
import { catchError, of } from 'rxjs';
import { AuthService } from '../../services/auth.service';
import { DevoirService } from '../../services/devoir.service';
import { UsersService } from '../../services/user.service';
import { Location } from '@angular/common';

@Component({
  selector: 'app-parent-devoirs',
  templateUrl: './parent-devoirs.component.html',
  styleUrls: ['./parent-devoirs.component.css']
})
export class ParentDevoirsComponent implements OnInit {
  devoirs: any[] = [];
  enfants: any[] = [];
  loading = false;
  errorMessage = '';
  parentId = 0;

  constructor(
    private devoirService: DevoirService,
    private authService: AuthService,
    private userService: UsersService,
    private location: Location
  ) {}

  ngOnInit(): void {
    this.parentId = this.authService.getUserId();
    this.loadDevoirs();
  }

  goBack(): void {
    this.location.back();
  }

  loadDevoirs(): void {
    this.loading = true;
    this.errorMessage = '';
    this.devoirs = [];

    if (!this.parentId) {
      this.errorMessage = 'Session invalide, veuillez vous reconnecter.';
      this.loading = false;
      return;
    }

    // Étape 1 : récupérer les enfants du parent
    // Essayer les deux endpoints disponibles
    this.userService.getEnfantsByParent(this.parentId).pipe(
      catchError(() => this.userService.getEnfantsByParentAlt(this.parentId).pipe(
        catchError(() => of(null))
      ))
    ).subscribe({
      next: (enfants) => {
        if (enfants === null) {
          this.errorMessage = 'Impossible de récupérer vos enfants. Vérifiez votre connexion.';
          this.loading = false;
          return;
        }

        this.enfants = enfants || [];
        console.log('[ParentDevoirs] enfants:', this.enfants);

        // Étape 2 : extraire les IDs de classes uniques
        const classIds = Array.from(new Set(
          this.enfants
            .map((e: any) => e?.classe?.id)
            .filter((id: any): id is number => !!id && typeof id === 'number')
        ));

        console.log('[ParentDevoirs] classIds:', classIds);

        if (classIds.length === 0) {
          // Enfants trouvés mais sans classe assignée
          this.errorMessage = this.enfants.length === 0
            ? 'Aucun enfant associé à votre compte.'
            : 'Vos enfants ne sont pas encore assignés à une classe.';
          this.loading = false;
          return;
        }

        // Étape 3 : charger les devoirs pour chaque classe
        const results: any[][] = [];
        let remaining = classIds.length;

        classIds.forEach((classeId: number) => {
          this.devoirService.getAll(classeId).subscribe({
            next: (items) => {
              results.push(items || []);
              remaining--;
              if (remaining === 0) this.setDevoirs(results);
            },
            error: () => {
              remaining--;
              if (remaining === 0) this.setDevoirs(results);
            }
          });
        });
      },
      error: () => {
        this.errorMessage = 'Impossible de récupérer vos enfants. Vérifiez votre connexion.';
        this.loading = false;
      }
    });
  }

  private setDevoirs(lists: any[][]): void {
    const byId = new Map<number, any>();
    lists.forEach(items => {
      (items || []).forEach((d: any) => {
        if (d?.id) byId.set(d.id, d);
      });
    });
    this.devoirs = Array.from(byId.values()).sort((a: any, b: any) =>
      new Date(a?.dateRemise || 0).getTime() - new Date(b?.dateRemise || 0).getTime()
    );
    this.loading = false;
  }

  openFile(devoir: any): void {
    if (!devoir?.fichierUrl) {
      this.errorMessage = 'Aucun fichier attaché à ce devoir.';
      return;
    }
    const fichierUrl = devoir.fichierUrl as string;
    const fileName = fichierUrl.split('/').pop() || `devoir_${devoir.id}`;

    // Utiliser l'endpoint sécurisé /devoirs/{id}/download (inclut le token JWT)
    this.devoirService.downloadDevoirFile(devoir.id).subscribe({
      next: (blob) => {
        this.devoirService.triggerBrowserDownload(blob, fileName);
      },
      error: (err) => {
        console.error('[ParentDevoirs] Erreur téléchargement:', err.status);
        this.errorMessage = 'Erreur lors du téléchargement du fichier.';
      }
    });
  }
}
