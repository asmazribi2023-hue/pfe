import { Component, OnInit } from '@angular/core';
import { FactureService, FactureDTO, CreateFactureRequest } from '../../services/facture.service';
import { ConfigurationTarifService, ConfigurationTarifDTO } from '../../services/configuration-tarif.service';
import { UsersService } from '../../services/user.service';
import { EleveService } from '../../services/eleve.service';

@Component({
  selector: 'app-factures',
  templateUrl: './factures.component.html',
  styleUrls: ['./factures.component.css']
})
export class FacturesComponent implements OnInit {
  factures: FactureDTO[] = [];
  parents: any[] = [];
  eleves: any[] = [];
  configurations: ConfigurationTarifDTO[] = [];
  
  showCreateModal = false;
  loading = false;
  loadingFactures = false;
  errorMessage = '';
  successMessage = '';
  
  createForm: CreateFactureRequest = {
    type: 'SCOLARITE',
    libelle: '',
    montant: 0,
    dateEcheance: '',
    anneeScolaire: '2025-2026',
    recurrent: false,
    eleveId: 0,
    parentId: 0,
    notes: ''
  };

  selectedEleve: any = null;

  constructor(
    private factureService: FactureService,
    private configurationTarifService: ConfigurationTarifService,
    private userService: UsersService,
    private eleveService: EleveService
  ) {}

  ngOnInit(): void {
    this.loadFactures();
    this.loadParents();
    this.loadEleves();
    this.loadConfigurations();
  }

  loadFactures(): void {
    this.loadingFactures = true;
    this.factureService.getAllFactures().subscribe({
      next: (factures) => {
        this.factures = factures;
        this.loadingFactures = false;
      },
      error: (error) => {
        console.error('Erreur chargement factures:', error);
        this.loadingFactures = false;
      }
    });
  }

  loadParents(): void {
    this.userService.getAllParents().subscribe({
      next: (parents: any) => {
        this.parents = parents;
      },
      error: (error: any) => {
        console.error('Erreur chargement parents:', error);
      }
    });
  }

  loadEleves(): void {
    this.eleveService.getAllEleves().subscribe({
      next: (eleves) => {
        this.eleves = eleves;
      },
      error: (error) => {
        console.error('Erreur chargement élèves:', error);
      }
    });
  }

  loadConfigurations(): void {
    this.configurationTarifService.getConfigurationsActives().subscribe({
      next: (configs) => {
        this.configurations = configs;
      },
      error: (error) => {
        console.error('Erreur chargement configurations:', error);
      }
    });
  }

  openCreateModal(): void {
    this.showCreateModal = true;
    this.resetForm();
  }

  closeCreateModal(): void {
    this.showCreateModal = false;
    this.resetForm();
  }

  resetForm(): void {
    this.createForm = {
      type: 'SCOLARITE',
      libelle: '',
      montant: 0,
      dateEcheance: '',
      anneeScolaire: '2025-2026',
      recurrent: false,
      eleveId: 0,
      parentId: 0,
      notes: ''
    };
    this.selectedEleve = null;
    this.errorMessage = '';
    this.successMessage = '';
  }

  onTypeChange(): void {
    const config = this.configurations.find(c => c.type === this.createForm.type);
    if (config) {
      this.createForm.montant = config.montantDefaut;
      this.createForm.libelle = config.description || '';
    }
  }

  onEleveChange(): void {
    this.selectedEleve = this.eleves.find(e => e.id === this.createForm.eleveId);
    if (this.selectedEleve && this.selectedEleve.parents && this.selectedEleve.parents.length > 0) {
      this.createForm.parentId = this.selectedEleve.parents[0].id;
    }
  }

  createFacture(): void {
    if (!this.createForm.eleveId || !this.createForm.parentId) {
      this.errorMessage = 'Veuillez sélectionner un élève et un parent';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.factureService.createFacture(this.createForm).subscribe({
      next: (facture) => {
        this.successMessage = 'Facture créée avec succès!';
        this.loading = false;
        setTimeout(() => {
          this.closeCreateModal();
          this.loadFactures();
        }, 1500);
      },
      error: (error) => {
        console.error('Erreur création facture:', error);
        this.errorMessage = 'Erreur lors de la création de la facture';
        this.loading = false;
      }
    });
  }

  annulerFacture(id: number): void {
    if (confirm('Êtes-vous sûr de vouloir annuler cette facture?')) {
      this.factureService.annulerFacture(id).subscribe({
        next: () => {
          this.loadFactures();
        },
        error: (error) => {
          console.error('Erreur annulation facture:', error);
        }
      });
    }
  }

  getTypeLabel(type: string): string {
    const labels: any = {
      'SCOLARITE': 'Frais de scolarité',
      'INSCRIPTION': 'Inscription annuelle',
      'ACTIVITE': 'Activités extra-scolaires',
      'CANTINE': 'Cantine',
      'TRANSPORT': 'Transport'
    };
    return labels[type] || type;
  }

  getStatutLabel(statut: string): string {
    const labels: any = {
      'EN_ATTENTE': 'En attente',
      'PAYEE': 'Payée',
      'ANNULEE': 'Annulée',
      'EXPIREE': 'Expirée'
    };
    return labels[statut] || statut;
  }

  getStatutClass(statut: string): string {
    const classes: any = {
      'EN_ATTENTE': 'badge-warning',
      'PAYEE': 'badge-success',
      'ANNULEE': 'badge-secondary',
      'EXPIREE': 'badge-danger'
    };
    return classes[statut] || 'badge-secondary';
  }

  formatDate(date: string | undefined): string {
    if (!date) return '-';
    return new Date(date).toLocaleDateString('fr-FR');
  }
}
