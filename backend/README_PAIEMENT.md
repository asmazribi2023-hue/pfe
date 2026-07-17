# Système de Paiement en Ligne

## Vue d'ensemble

Le système de paiement en ligne permet aux parents de payer les frais scolaires directement via l'application web. Les administrateurs peuvent créer des factures et suivre tous les paiements.

## Fonctionnalités

### Pour les parents
- ✅ Voir toutes les factures en attente de paiement
- ✅ Effectuer des paiements en ligne par carte bancaire
- ✅ Consulter l'historique des paiements
- ✅ Télécharger les reçus/factures (à implémenter)
- ✅ Recevoir des notifications de paiement (à implémenter)

### Pour les administrateurs
- ✅ Créer des factures pour les élèves
- ✅ Voir toutes les factures et transactions
- ✅ Suivre les paiements en attente
- ✅ Annuler des factures
- ✅ Configurer les tarifs par défaut
- ✅ Générer des factures récurrentes mensuelles (à implémenter)

## Types de paiement

1. **SCOLARITE** - Frais de scolarité mensuels
2. **INSCRIPTION** - Frais d'inscription annuels
3. **ACTIVITE** - Activités extra-scolaires
4. **CANTINE** - Cantine scolaire
5. **TRANSPORT** - Transport scolaire

## Structure de la base de données

### Table: factures
- `id` - Identifiant unique
- `numero_facture` - Numéro de facture (FAC-YYYYMMDD-0001)
- `type` - Type de facture (SCOLARITE, INSCRIPTION, etc.)
- `libelle` - Description de la facture
- `montant` - Montant à payer
- `statut` - Statut (EN_ATTENTE, PAYEE, ANNULEE, EXPIREE)
- `date_emission` - Date de création
- `date_echeance` - Date limite de paiement
- `date_paiement` - Date du paiement effectif
- `mois_concerne` - Mois concerné (pour paiements mensuels)
- `annee_scolaire` - Année scolaire (ex: 2025-2026)
- `recurrent` - Si paiement récurrent
- `eleve_id` - Référence à l'élève
- `parent_id` - Référence au parent
- `notes` - Notes additionnelles

### Table: transactions
- `id` - Identifiant unique
- `numero_transaction` - Numéro de transaction (TRX-YYYYMMDDHHMMSS)
- `facture_id` - Référence à la facture
- `montant` - Montant de la transaction
- `statut` - Statut (EN_COURS, REUSSIE, ECHOUEE, ANNULEE)
- `methode_paiement` - Méthode (CARTE_BANCAIRE, VIREMENT, ESPECES, CHEQUE)
- `date_transaction` - Date de la transaction
- `dernier_quatre_chiffres` - 4 derniers chiffres de la carte
- `nom_titulaire` - Nom sur la carte
- `reference_paiement` - Référence bancaire
- `code_autorisation` - Code d'autorisation
- `message_erreur` - Message d'erreur en cas d'échec
- `parent_id` - Référence au parent

### Table: configuration_tarifs
- `id` - Identifiant unique
- `type` - Type de facture
- `montant_defaut` - Montant par défaut
- `description` - Description
- `actif` - Si actif
- `annee_scolaire` - Année scolaire

## API Endpoints

### Factures
- `GET /api/v1/factures` - Liste toutes les factures (ADMIN)
- `GET /api/v1/factures/{id}` - Détails d'une facture
- `GET /api/v1/factures/parent/{parentId}` - Factures d'un parent
- `GET /api/v1/factures/parent/{parentId}/en-attente` - Factures en attente d'un parent
- `GET /api/v1/factures/eleve/{eleveId}` - Factures d'un élève
- `POST /api/v1/factures` - Créer une facture (ADMIN)
- `DELETE /api/v1/factures/{id}` - Annuler une facture (ADMIN)

### Paiements
- `POST /api/v1/paiements/effectuer` - Effectuer un paiement

### Transactions
- `GET /api/v1/transactions` - Liste toutes les transactions (ADMIN)
- `GET /api/v1/transactions/{id}` - Détails d'une transaction
- `GET /api/v1/transactions/parent/{parentId}` - Transactions d'un parent
- `GET /api/v1/transactions/facture/{factureId}` - Transaction d'une facture

### Tarifs
- `GET /api/v1/tarifs` - Liste toutes les configurations (ADMIN)
- `GET /api/v1/tarifs/actifs` - Configurations actives
- `GET /api/v1/tarifs/type/{type}` - Configuration par type
- `POST /api/v1/tarifs` - Créer/modifier une configuration (ADMIN)
- `DELETE /api/v1/tarifs/{id}` - Supprimer une configuration (ADMIN)

## Installation

### 1. Base de données
Exécuter le script SQL:
```bash
mysql -u root -p ecole_primaire < scripts/create_paiement_tables.sql
```

### 2. Backend
Le backend est déjà configuré avec tous les contrôleurs, services et entités nécessaires.

### 3. Frontend
Les composants sont déjà créés et intégrés dans le routing.

## Utilisation

### Créer une facture (Admin)
1. Aller dans "Factures" dans le menu admin
2. Cliquer sur "Créer une facture"
3. Remplir le formulaire:
   - Sélectionner le type de facture
   - Le montant et le libellé se remplissent automatiquement
   - Sélectionner l'élève concerné
   - Sélectionner le parent
   - Définir la date d'échéance
   - Cocher "récurrent" si c'est un paiement mensuel
4. Cliquer sur "Créer la facture"

### Effectuer un paiement (Parent)
1. Aller dans "Paiements" dans le menu
2. Voir la liste des factures en attente
3. Cliquer sur "Payer" pour une facture
4. Remplir les informations de paiement:
   - Nom du titulaire
   - Numéro de carte bancaire
   - Date d'expiration
   - CVV
5. Cliquer sur "Confirmer le paiement"
6. Le paiement est traité (simulation)

### Consulter l'historique (Parent)
1. Aller dans "Paiements"
2. Cliquer sur l'onglet "Historique des paiements"
3. Voir toutes les transactions effectuées

## Sécurité

⚠️ **IMPORTANT**: Le système actuel utilise une simulation de paiement pour le développement.

### Pour la production, il faut:
1. Intégrer une vraie passerelle de paiement:
   - **Tunisie**: CMI, PayZone, Clictopay
   - **International**: Stripe, PayPal
2. Crypter les données sensibles
3. Utiliser HTTPS obligatoirement
4. Implémenter la conformité PCI-DSS
5. Ajouter l'authentification 3D Secure
6. Logger tous les paiements pour audit

## Améliorations futures

### À court terme
- [ ] Génération de factures PDF
- [ ] Envoi d'emails de confirmation
- [ ] Notifications de paiements
- [ ] Reçus téléchargeables

### À moyen terme
- [ ] Paiements récurrents automatiques
- [ ] Rappels de paiement automatiques
- [ ] Dashboard financier pour admin
- [ ] Statistiques de paiements
- [ ] Export des données comptables

### À long terme
- [ ] Intégration passerelle de paiement réelle
- [ ] Paiement en plusieurs fois
- [ ] Gestion des remboursements
- [ ] Application mobile pour paiements
- [ ] QR codes pour paiements

## Support

Pour toute question ou problème, contactez l'équipe de développement.
