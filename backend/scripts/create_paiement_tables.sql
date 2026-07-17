-- Script de création des tables pour le système de paiement en ligne

-- Table de configuration des tarifs
CREATE TABLE IF NOT EXISTS configuration_tarifs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(50) UNIQUE NOT NULL,
    montant_defaut DECIMAL(10, 2) NOT NULL,
    description VARCHAR(500),
    actif BOOLEAN DEFAULT TRUE,
    annee_scolaire VARCHAR(20)
);

-- Table des factures
CREATE TABLE IF NOT EXISTS factures (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero_facture VARCHAR(50) UNIQUE NOT NULL,
    type VARCHAR(50) NOT NULL,
    libelle VARCHAR(255) NOT NULL,
    montant DECIMAL(10, 2) NOT NULL,
    statut VARCHAR(20) NOT NULL,
    date_emission DATE NOT NULL,
    date_echeance DATE,
    date_paiement DATETIME,
    mois_concerne VARCHAR(20),
    annee_scolaire VARCHAR(20),
    recurrent BOOLEAN DEFAULT FALSE,
    eleve_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL,
    notes TEXT,
    FOREIGN KEY (eleve_id) REFERENCES eleve(id) ON DELETE CASCADE,
    FOREIGN KEY (parent_id) REFERENCES user(id) ON DELETE CASCADE
);

-- Table des transactions
CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero_transaction VARCHAR(50) UNIQUE NOT NULL,
    facture_id BIGINT NOT NULL,
    montant DECIMAL(10, 2) NOT NULL,
    statut VARCHAR(20) NOT NULL,
    methode_paiement VARCHAR(50) NOT NULL,
    date_transaction DATETIME NOT NULL,
    dernier_quatre_chiffres VARCHAR(4),
    nom_titulaire VARCHAR(255),
    reference_paiement VARCHAR(100),
    code_autorisation VARCHAR(50),
    message_erreur TEXT,
    parent_id BIGINT NOT NULL,
    FOREIGN KEY (facture_id) REFERENCES factures(id) ON DELETE CASCADE,
    FOREIGN KEY (parent_id) REFERENCES user(id) ON DELETE CASCADE
);

-- Insertion des configurations de tarifs par défaut
INSERT INTO configuration_tarifs (type, montant_defaut, description, actif, annee_scolaire) VALUES
('SCOLARITE', 500.00, 'Frais de scolarité mensuels', TRUE, '2025-2026'),
('INSCRIPTION', 1000.00, 'Frais d\'inscription annuels', TRUE, '2025-2026'),
('ACTIVITE', 100.00, 'Activités extra-scolaires', TRUE, '2025-2026'),
('CANTINE', 150.00, 'Cantine scolaire mensuelle', TRUE, '2025-2026'),
('TRANSPORT', 80.00, 'Transport scolaire mensuel', TRUE, '2025-2026')
ON DUPLICATE KEY UPDATE montant_defaut=VALUES(montant_defaut);

-- Index pour améliorer les performances
CREATE INDEX idx_factures_parent ON factures(parent_id);
CREATE INDEX idx_factures_eleve ON factures(eleve_id);
CREATE INDEX idx_factures_statut ON factures(statut);
CREATE INDEX idx_factures_type ON factures(type);
CREATE INDEX idx_transactions_parent ON transactions(parent_id);
CREATE INDEX idx_transactions_facture ON transactions(facture_id);
CREATE INDEX idx_transactions_statut ON transactions(statut);
