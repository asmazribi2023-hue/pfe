import { Component, OnInit } from '@angular/core';
import { TravailDemandeDTO, TravailDemandeService } from '../../services/travail-demande.service';
import { MatiereService } from '../../services/matiere.service';
import { ClasseService } from '../../services/classe.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-travaux-demandes',
  templateUrl: './travaux-demandes.component.html',
  styleUrls: ['./travaux-demandes.component.css']
})
export class TravauxDemandesComponent implements OnInit {

  travaux: TravailDemandeDTO[] = [];
  matieres: any[] = [];
  classes: any[] = [];
  loading = false;
  showModal = false;
  editingTravail: TravailDemandeDTO | null = null;

  formData: TravailDemandeDTO = {
    titre: '',
    description: '',
    date: new Date().toISOString().split('T')[0],
    classe: undefined,
    matiere: undefined
  };

  constructor(
    private travailDemandeService: TravailDemandeService,
    private matiereService: MatiereService,
    private classeService: ClasseService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    
    this.travailDemandeService.getAll().subscribe({
      next: (data) => {
        console.log('Travaux reçus:', data);
        this.travaux = data || [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Erreur chargement travaux:', err);
        this.toastService.error('Erreur lors du chargement des travaux demandés');
        this.travaux = [];
        this.loading = false;
      }
    });

    this.matiereService.getAll().subscribe({
      next: (data: any) => {
        console.log('Matières reçues:', data);
        this.matieres = data || [];
      },
      error: (err) => {
        console.error('Erreur chargement matières:', err);
        this.toastService.error('Erreur lors du chargement des matières');
        this.matieres = [];
      }
    });

    this.classeService.getAll().subscribe({
      next: (data: any) => {
        console.log('Classes reçues:', data);
        this.classes = data || [];
      },
      error: (err) => {
        console.error('Erreur chargement classes:', err);
        this.toastService.error('Erreur lors du chargement des classes');
        this.classes = [];
      }
    });
  }

  openAddModal(): void {
    this.editingTravail = null;
    this.formData = {
      titre: '',
      description: '',
      date: new Date().toISOString().split('T')[0],
      classe: undefined,
      matiere: undefined
    };
    this.showModal = true;
  }

  openEditModal(travail: TravailDemandeDTO): void {
    this.editingTravail = travail;
    this.formData = {
      ...travail,
      date: travail.date
    };
    this.showModal = true;
  }

  closeModal(): void {
    this.showModal = false;
    this.editingTravail = null;
  }

  save(): void {
    if (!this.formData.titre || !this.formData.date) {
      this.toastService.error('Veuillez remplir tous les champs obligatoires');
      return;
    }

    if (this.editingTravail?.id) {
      this.travailDemandeService.update(this.editingTravail.id, this.formData).subscribe({
        next: () => {
          this.toastService.success('Travail modifié avec succès');
          this.closeModal();
          this.loadData();
        },
        error: () => this.toastService.error('Erreur lors de la modification')
      });
    } else {
      this.travailDemandeService.create(this.formData).subscribe({
        next: () => {
          this.toastService.success('Travail ajouté avec succès');
          this.closeModal();
          this.loadData();
        },
        error: () => this.toastService.error('Erreur lors de l\'ajout')
      });
    }
  }

  delete(travail: TravailDemandeDTO): void {
    if (!travail.id) return;
    
    if (confirm(`Voulez-vous vraiment supprimer le travail "${travail.titre}" ?`)) {
      this.travailDemandeService.delete(travail.id).subscribe({
        next: () => {
          this.toastService.success('Travail supprimé avec succès');
          this.loadData();
        },
        error: () => this.toastService.error('Erreur lors de la suppression')
      });
    }
  }

  onClasseChange(event: any): void {
    const classeId = parseInt(event.target.value);
    const classe = this.classes.find(c => c.id === classeId);
    this.formData.classe = classe ? { id: classe.id, nom: classe.nom } : undefined;
  }

  onMatiereChange(event: any): void {
    const matiereId = parseInt(event.target.value);
    const matiere = this.matieres.find(m => m.id === matiereId);
    this.formData.matiere = matiere ? { id: matiere.id, nom: matiere.nom } : undefined;
  }
}
