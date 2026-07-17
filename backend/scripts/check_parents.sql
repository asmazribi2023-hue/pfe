-- Script pour vérifier les parents inscrits dans la base de données
USE ecoleprimaire;

-- Afficher tous les parents inscrits
SELECT 
    id,
    email,
    nom,
    prenom,
    telephone,
    active,
    role,
    created_at
FROM users 
WHERE role = 'PARENT' 
ORDER BY created_at DESC;

-- Afficher le nombre total de parents
SELECT COUNT(*) as total_parents FROM users WHERE role = 'PARENT';

-- Afficher les parents actifs
SELECT COUNT(*) as active_parents FROM users WHERE role = 'PARENT' AND active = true;
