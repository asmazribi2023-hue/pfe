import { Component, OnInit } from '@angular/core';
import { FactureService, FactureDTO } from '../../services/facture.service';
import { PaiementService } from '../../services/paiement.service';
import { TransactionService, TransactionDTO } from '../../services/transaction.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-paiements',
  templateUrl: './paiements.component.html',
  styleUrls: ['./paiements.component.css']
})
export class PaiementsComponent implements OnInit {
  currentUser: any;
  facturesEnAttente: FactureDTO[] = [];
  facturesPayees: FactureDTO[] = [];
  historiqueTransactions: TransactionDTO[] = [];
  
  showPaiementModal = false;
  selectedFacture: FactureDTO | null = null;
  paiementForm = {
    numeroCarte: '',
    nomTitulaire: '',
    dateExpiration: '',
    cvv: '',
    methodePaiement: 'CARTE_BANCAIRE'
  };
  
  loading = false;
  loadingFactures = false;
  errorMessage = '';
  successMessage = '';
  
  activeTab = 'factures'; // factures, historique

  constructor(
    private factureService: FactureService,
    private paiementService: PaiementService,
    private transactionService: TransactionService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    const userId = this.authService.getUserId();
    if (userId) {
      this.currentUser = { id: userId };
      this.loadFactures();
      this.loadHistorique();
    }
  }

  loadFactures(): void {
    this.loadingFactures = true;
    this.factureService.getFacturesByParent(this.currentUser.id).subscribe({
      next: (factures) => {
        this.facturesEnAttente = factures.filter(f => f.statut === 'EN_ATTENTE');
        this.facturesPayees = factures.filter(f => f.statut === 'PAYEE');
        this.loadingFactures = false;
      },
      error: (error) => {
        console.error('Erreur chargement factures:', error);
        this.errorMessage = 'Erreur lors du chargement des factures';
        this.loadingFactures = false;
      }
    });
  }

  loadHistorique(): void {
    this.transactionService.getTransactionsByParent(this.currentUser.id).subscribe({
      next: (transactions) => {
        this.historiqueTransactions = transactions;
      },
      error: (error) => {
        console.error('Erreur chargement historique:', error);
      }
    });
  }

  openPaiementModal(facture: FactureDTO): void {
    this.selectedFacture = facture;
    this.showPaiementModal = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.resetPaiementForm();
  }

  closePaiementModal(): void {
    this.showPaiementModal = false;
    this.selectedFacture = null;
    this.resetPaiementForm();
  }

  resetPaiementForm(): void {
    this.paiementForm = {
      numeroCarte: '',
      nomTitulaire: '',
      dateExpiration: '',
      cvv: '',
      methodePaiement: 'CARTE_BANCAIRE'
    };
  }

  effectuerPaiement(): void {
    if (!this.selectedFacture) return;

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    const request = {
      factureId: this.selectedFacture.id!,
      methodePaiement: this.paiementForm.methodePaiement,
      numeroCarte: this.paiementForm.numeroCarte,
      nomTitulaire: this.paiementForm.nomTitulaire,
      dateExpiration: this.paiementForm.dateExpiration,
      cvv: this.paiementForm.cvv
    };

    this.paiementService.effectuerPaiement(request).subscribe({
      next: (transaction) => {
        this.successMessage = 'Paiement effectué avec succès!';
        this.loading = false;
        setTimeout(() => {
          this.closePaiementModal();
          this.loadFactures();
          this.loadHistorique();
        }, 2000);
      },
      error: (error) => {
        console.error('Erreur paiement:', error);
        this.errorMessage = 'Échec du paiement. Veuillez réessayer.';
        this.loading = false;
      }
    });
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
      'EXPIREE': 'Expirée',
      'EN_COURS': 'En cours',
      'REUSSIE': 'Réussie',
      'ECHOUEE': 'Échouée'
    };
    return labels[statut] || statut;
  }

  getStatutClass(statut: string): string {
    const classes: any = {
      'EN_ATTENTE': 'badge-warning',
      'PAYEE': 'badge-success',
      'REUSSIE': 'badge-success',
      'ANNULEE': 'badge-secondary',
      'EXPIREE': 'badge-danger',
      'EN_COURS': 'badge-info',
      'ECHOUEE': 'badge-danger'
    };
    return classes[statut] || 'badge-secondary';
  }

  formatDate(date: string | undefined): string {
    if (!date) return '-';
    return new Date(date).toLocaleDateString('fr-FR');
  }

  formatDateTime(date: string | undefined): string {
    if (!date) return '-';
    return new Date(date).toLocaleString('fr-FR');
  }
}
