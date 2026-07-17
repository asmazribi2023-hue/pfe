import { AfterViewInit, Component, ElementRef, OnDestroy, ViewChild } from '@angular/core';
import { Chart } from 'chart.js/auto';
import { StatsService } from '../../services/stats.service';
import { AnnonceDTO, AnnonceService } from '../../services/annonce.service';

@Component({
  selector: 'app-stats',
  templateUrl: './stats.component.html',
  styleUrls: ['./stats.component.css']
})
export class StatsComponent implements AfterViewInit, OnDestroy {
  @ViewChild('absenceChart') absenceChartRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('notesChart') notesChartRef?: ElementRef<HTMLCanvasElement>;

  overview = {
    totalEleves: 0,
    totalEnseignants: 0,
    totalParents: 0,
    totalClasses: 0
  };
  latestAnnonces: AnnonceDTO[] = [];

  private absenceChart?: Chart;
  private notesChart?: Chart;

  constructor(
    private statsService: StatsService,
    private annonceService: AnnonceService
  ) {}

  ngAfterViewInit(): void {
    this.loadOverview();
    this.loadAbsenceChart();
    this.loadNotesChart();
    this.loadLatestAnnonces();
  }

  ngOnDestroy(): void {
    this.absenceChart?.destroy();
    this.notesChart?.destroy();
  }

  private loadOverview(): void {
    this.statsService.getOverview().subscribe(data => {
      this.overview = data || this.overview;
    });
  }

  private loadAbsenceChart(): void {
    this.statsService.getAbsences().subscribe(data => {
      const labels = (data.byClasse || []).map(i => i.classe);
      const values = (data.byClasse || []).map(i => i.count);
      this.absenceChart?.destroy();
      if (!this.absenceChartRef) return;
      this.absenceChart = new Chart(this.absenceChartRef.nativeElement, {
        type: 'bar',
        data: {
          labels,
          datasets: [{
            label: 'Absences par classe',
            data: values,
            backgroundColor: '#f97316'
          }]
        },
        options: {
          responsive: true,
          maintainAspectRatio: false
        }
      });
    });
  }

  private loadNotesChart(): void {
    this.statsService.getNotes().subscribe(data => {
      const labels = (data.distributionByClasse || []).map(i => i.classe);
      const values = (data.distributionByClasse || []).map(i => i.moyenne);
      this.notesChart?.destroy();
      if (!this.notesChartRef) return;
      this.notesChart = new Chart(this.notesChartRef.nativeElement, {
        type: 'bar',
        data: {
          labels,
          datasets: [{
            label: 'Moyenne par classe',
            data: values,
            backgroundColor: '#0ea5e9'
          }]
        },
        options: {
          responsive: true,
          maintainAspectRatio: false
        }
      });
    });
  }

  private loadLatestAnnonces(): void {
    this.annonceService.getAll().subscribe(data => {
      this.latestAnnonces = (data || []).slice(0, 5);
    });
  }
}
