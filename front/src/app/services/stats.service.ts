import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface OverviewStats {
  totalEleves: number;
  totalEnseignants: number;
  totalParents: number;
  totalClasses: number;
}

export interface AbsenceStats {
  byClasse: Array<{ classe: string; count: number }>;
  topAbsents: Array<{ eleve: string; count: number }>;
}

export interface NotesStats {
  distributionByClasse: Array<{ classe: string; moyenne: number }>;
}

@Injectable({ providedIn: 'root' })
export class StatsService {
  constructor(private api: ApiService) {}

  getOverview(): Observable<OverviewStats> {
    return this.api.get<OverviewStats>('/stats/overview');
  }

  getAbsences(): Observable<AbsenceStats> {
    return this.api.get<AbsenceStats>('/stats/absences');
  }

  getNotes(): Observable<NotesStats> {
    return this.api.get<NotesStats>('/stats/notes');
  }
}
