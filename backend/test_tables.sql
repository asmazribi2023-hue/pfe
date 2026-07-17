-- Vérifier si les tables de paiement existent
SHOW TABLES LIKE 'factures';
SHOW TABLES LIKE 'transactions';
SHOW TABLES LIKE 'configuration_tarifs';

-- Si les tables existent, afficher leur structure
DESCRIBE factures;
DESCRIBE transactions;
DESCRIBE configuration_tarifs;

-- Compter les configurations existantes
SELECT COUNT(*) as nb_configs FROM configuration_tarifs;
