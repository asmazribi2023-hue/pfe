-- Script pour créer la table travaux_demandes
-- À exécuter dans votre base de données MySQL

CREATE TABLE IF NOT EXISTS travaux_demandes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    titre VARCHAR(255) NOT NULL,
    description TEXT,
    date DATE NOT NULL,
    classe_id BIGINT,
    matiere_id BIGINT,
    enseignant_id BIGINT,
    
    CONSTRAINT fk_travaux_classe FOREIGN KEY (classe_id) 
        REFERENCES classes(id) ON DELETE CASCADE,
    
    CONSTRAINT fk_travaux_matiere FOREIGN KEY (matiere_id) 
        REFERENCES matieres(id) ON DELETE SET NULL,
    
    CONSTRAINT fk_travaux_enseignant FOREIGN KEY (enseignant_id) 
        REFERENCES enseignants(id) ON DELETE SET NULL,
    
    INDEX idx_travaux_classe (classe_id),
    INDEX idx_travaux_date (date),
    INDEX idx_travaux_classe_date (classe_id, date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Commentaires sur les colonnes
ALTER TABLE travaux_demandes 
    MODIFY COLUMN titre VARCHAR(255) NOT NULL COMMENT 'Titre du travail demandé',
    MODIFY COLUMN description TEXT COMMENT 'Description détaillée du travail',
    MODIFY COLUMN date DATE NOT NULL COMMENT 'Date du travail demandé';

-- Afficher la structure de la table
DESCRIBE travaux_demandes;
