import { Component, OnInit } from '@angular/core';
import { forkJoin, of } from 'rxjs';
import { AbsenceService } from '../../services/absence.service';
import { AuthService } from '../../services/auth.service';
import { ClasseService } from '../../services/classe.service';
import { EmploiTempsService } from '../../services/emploi-temps.service';
import { NoteService } from '../../services/note.service';

@Component({
  selector: 'app-enseignant-home',
  templateUrl: './enseignant-home.component.html',
  styleUrls: ['./enseignant-home.component.css']
})
export class EnseignantHomeComponent implements OnInit {
  today = '';
  todayLabel = '';

  stats = {
    classes: 0,
    eleves: 0,
    absences: 0,
    notes: 0
  };

  myClasses: any[] = [];
  todaySchedule: any[] = [];

  constructor(
    private classeService: ClasseService,
    private absenceService: AbsenceService,
    private noteService: NoteService,
    private emploiService: EmploiTempsService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    const d = new Date();
    this.today = d.toLocaleDateString('fr-FR', {
      weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
    });
    this.todayLabel = this.prettyDay(this.getTodayKey());
    this.loadStats();
  }

  private loadStats(): void {
    const teacherId = this.authService.getUserId();

    forkJoin({
      classes: this.classeService.getAll(),
      emploi: this.emploiService.getByEnseignant(teacherId)
    }).subscribe({
      next: ({ classes, emploi }) => {
        const allClasses = classes || [];
        this.myClasses = allClasses.filter((c: any) => c.enseignantPrincipal?.id === teacherId);

        // Fallback if class teacher linkage is missing but schedule has class references
        if (this.myClasses.length === 0) {
          const byId = new Map<number, any>();
          (emploi || []).forEach((slot: any) => {
            if (slot?.classe?.id && !byId.has(slot.classe.id)) {
              byId.set(slot.classe.id, slot.classe);
            }
          });
          this.myClasses = Array.from(byId.values()).map((c: any) => ({
            id: c.id,
            nom: c.nom,
            eleveCount: c.eleveCount || 0
          }));
        }

        const classIds = this.myClasses
          .map((c: any) => c?.id)
          .filter((id: number | undefined): id is number => !!id);

        this.stats.classes = classIds.length;
        this.stats.eleves = this.myClasses.reduce((sum: number, c: any) => sum + (c.eleveCount || 0), 0);

        this.todaySchedule = (emploi || [])
          .filter((s: any) => (s?.jour || '').toString().toUpperCase() === this.getTodayKey())
          .sort((a: any, b: any) => (a.heureDebut || '').localeCompare(b.heureDebut || ''));

        const absenceRequests = classIds.map((id: number) => this.absenceService.getAll(undefined, id));
        const noteRequests = classIds.map((id: number) => this.noteService.getAll(id));

        forkJoin({
          absencesByClass: absenceRequests.length > 0 ? forkJoin(absenceRequests) : of([]),
          notesByClass: noteRequests.length > 0 ? forkJoin(noteRequests) : of([])
        }).subscribe({
          next: ({ absencesByClass, notesByClass }) => {
            this.stats.absences = (absencesByClass || []).reduce((sum: number, arr: any[]) => sum + (arr || []).length, 0);
            this.stats.notes = (notesByClass || []).reduce((sum: number, arr: any[]) => sum + (arr || []).length, 0);
          },
          error: () => {
            this.stats.absences = 0;
            this.stats.notes = 0;
          }
        });
      },
      error: () => {
        this.stats = { classes: 0, eleves: 0, absences: 0, notes: 0 };
        this.myClasses = [];
        this.todaySchedule = [];
      }
    });
  }

  private getTodayKey(): string {
    const map = ['DIMANCHE', 'LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI', 'SAMEDI'];
    return map[new Date().getDay()];
  }

  private prettyDay(day: string): string {
    const labels: Record<string, string> = {
      LUNDI: 'Lundi',
      MARDI: 'Mardi',
      MERCREDI: 'Mercredi',
      JEUDI: 'Jeudi',
      VENDREDI: 'Vendredi',
      SAMEDI: 'Samedi',
      DIMANCHE: 'Dimanche'
    };
    return labels[day] || day;
  }

  getClasseInitials(classe: any): string {
    const nom = (classe?.nom || '').trim();
    if (!nom) {
      return 'CL';
    }
    const parts = nom.split(/\s+/).filter(Boolean);
    if (parts.length === 1) {
      return parts[0].substring(0, 2).toUpperCase();
    }
    return `${parts[0].charAt(0)}${parts[1].charAt(0)}`.toUpperCase();
  }
}
