-- Script pour supprimer la colonne grade de la table enseignants
-- À exécuter manuellement dans MySQL Workbench ou ligne de commande

USE ecoleprimaire;

-- Vérifier si la colonne existe avant de la supprimer
SELECT COLUMN_NAME 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'ecoleprimaire' 
  AND TABLE_NAME = 'enseignants' 
  AND COLUMN_NAME = 'grade';

-- Si la colonne existe, la supprimer
ALTER TABLE enseignants DROP COLUMN IF EXISTS grade;

-- Vérification : afficher la structure de la table
DESCRIBE enseignants;
