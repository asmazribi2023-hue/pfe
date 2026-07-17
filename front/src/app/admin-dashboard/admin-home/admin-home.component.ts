import { AfterViewInit, Component, ElementRef, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { Chart } from 'chart.js/auto';
import { UsersService } from '../../services/user.service';
import { ClasseService } from '../../services/classe.service';
import { StatsService } from '../../services/stats.service';
import { AnnonceService } from '../../services/annonce.service';
import Swal from 'sweetalert2';

@Component({
  selector: 'app-admin-home',
  templateUrl: './admin-home.component.html',
  styleUrls: ['./admin-home.component.css']
})
export class AdminHomeComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('absenceChart') absenceChartRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('notesChart') notesChartRef?: ElementRef<HTMLCanvasElement>;

  today = '';
  announcement = '';
  stats: any = {};

  recentUsers: any[] = [];
  recentClasses: any[] = [];
  notifications = [
    { date: '21/04/2026', text: '3 absences non justifiées signalées ce matin.',               color: '#F0820F' },
    { date: '20/04/2026', text: 'Compte parent bloqué (sécurité).',                         color: '#E53935' },
    { date: '19/04/2026', text: 'Bulletins trimestriels disponibles.',  color: '#4CAF50' },
  ];
  private absenceChart?: Chart;
  private notesChart?: Chart;

  constructor(
    private statsService: StatsService,
    private annonceService: AnnonceService,
    private userService: UsersService,
    private classeService: ClasseService
  ) {}

  ngOnInit() {
    const d = new Date();
    this.today = d.toLocaleDateString('fr-FR', {
      weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
    });
    this.loadStats();
    this.loadRecentData();
  }

  ngAfterViewInit(): void {
    this.loadAbsenceChart();
    this.loadNotesChart();
  }

  ngOnDestroy(): void {
    this.absenceChart?.destroy();
    this.notesChart?.destroy();
  }

  loadStats() {
    this.statsService.getOverview().subscribe({
      next: (data: any) => {
        this.stats = {
          eleves: data?.totalEleves ?? 0,
          enseignants: data?.totalEnseignants ?? 0,
          parents: data?.totalParents ?? 0,
          classes: data?.totalClasses ?? 0
        };
      },
      error: (err: any) => console.error('Error loading stats', err)
    });
  }

  loadRecentData() {
    this.userService.getAllEnseignants().subscribe(data => this.recentUsers = data.slice(0, 4));
    this.classeService.getAll().subscribe(data => this.recentClasses = data.slice(0, 4));
  }

  loadAbsenceChart(): void {
    this.statsService.getAbsences().subscribe({
      next: (data) => {
        const labels = (data?.byClasse || []).map((i: any) => i.classe);
        const values = (data?.byClasse || []).map((i: any) => i.count);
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
      }
    });
  }

  loadNotesChart(): void {
    this.statsService.getNotes().subscribe({
      next: (data) => {
        const labels = (data?.distributionByClasse || []).map((i: any) => i.classe);
        const values = (data?.distributionByClasse || []).map((i: any) => i.moyenne);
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
      }
    });
  }

  getInitials(u: any): string {
    if (!u.nom) return '??';
    return (u.nom[0] + (u.prenom ? u.prenom[0] : '')).toUpperCase();
  }

  getRoleLabel(u: any): string {
    if (u.specialite) return 'Enseignant · ' + u.specialite;
    return 'Enseignant';
  }

  sendAnnouncement() {
    if (this.announcement.trim()) {
      const newAnnonce = {
        titre: "Annonce Admin",
        contenu: this.announcement,
        audience: "SCHOOL",
        classeId: null
      };
      this.annonceService.create(newAnnonce).subscribe({
        next: () => {
          Swal.fire('Succès', 'Annonce publiée', 'success');
          this.announcement = '';
        },
        error: (err: any) => console.error('Error sending announcement', err)
      });
    }
  }
}
