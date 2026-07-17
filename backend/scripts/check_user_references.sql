-- Script SQL pour vérifier toutes les références à un utilisateur avant suppression
-- Remplacer {USER_ID} par l'ID de l'utilisateur à supprimer

-- 1. Vérifier les messages
SELECT 'Messages expédiés' AS type, COUNT(*) AS count FROM message WHERE expediteur_id = {USER_ID}
UNION ALL
SELECT 'Messages reçus', COUNT(*) FROM message WHERE destinataire_id = {USER_ID}

-- 2. Vérifier les rendez-vous (enseignant)
UNION ALL
SELECT 'Rendez-vous enseignant', COUNT(*) FROM rendez_vous WHERE enseignant_id = {USER_ID}

-- 3. Vérifier les rendez-vous (parent)
UNION ALL
SELECT 'Rendez-vous parent', COUNT(*) FROM rendez_vous WHERE parent_id = {USER_ID}

-- 4. Vérifier les annonces
UNION ALL
SELECT 'Annonces', COUNT(*) FROM annonces WHERE auteur_id = {USER_ID}

-- 5. Vérifier les notes
UNION ALL
SELECT 'Notes (enseignant)', COUNT(*) FROM note WHERE enseignant_id = {USER_ID}

-- 6. Vérifier les devoirs
UNION ALL
SELECT 'Devoirs', COUNT(*) FROM emploi_de_devoir WHERE enseignant_id = {USER_ID}

-- 7. Vérifier l'emploi du temps
UNION ALL
SELECT 'Emploi du temps', COUNT(*) FROM emploi_du_temps WHERE enseignant_id = {USER_ID}

-- 8. Vérifier les classes (enseignant)
UNION ALL
SELECT 'Classes enseignées', COUNT(*) FROM classe_enseignant WHERE enseignant_id = {USER_ID}

-- 9. Vérifier les élèves (parent)
UNION ALL
SELECT 'Enfants', COUNT(*) FROM eleve_parent WHERE parent_id = {USER_ID}

-- 10. Vérifier les tokens de réinitialisation
UNION ALL
SELECT 'Password tokens', COUNT(*) FROM password_reset_token WHERE user_id = {USER_ID};

-- Pour avoir plus de détails, décommentez les requêtes ci-dessous:

-- SELECT * FROM message WHERE expediteur_id = {USER_ID} OR destinataire_id = {USER_ID};
-- SELECT * FROM rendez_vous WHERE enseignant_id = {USER_ID} OR parent_id = {USER_ID};
-- SELECT * FROM annonces WHERE auteur_id = {USER_ID};
-- SELECT * FROM note WHERE enseignant_id = {USER_ID};
-- SELECT * FROM emploi_de_devoir WHERE enseignant_id = {USER_ID};
-- SELECT * FROM emploi_du_temps WHERE enseignant_id = {USER_ID};
-- SELECT * FROM classe_enseignant WHERE enseignant_id = {USER_ID};
-- SELECT * FROM eleve_parent WHERE parent_id = {USER_ID};
-- SELECT * FROM password_reset_token WHERE user_id = {USER_ID};
