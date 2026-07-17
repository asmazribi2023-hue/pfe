package com.example.EcolePrimaire.entities;

public enum StatutTransaction {
    EN_COURS("En cours de traitement"),
    REUSSIE("Réussie"),
    ECHOUEE("Échouée"),
    ANNULEE("Annulée"),
    REMBOURSEE("Remboursée");
    
    private final String libelle;
    
    StatutTransaction(String libelle) {
        this.libelle = libelle;
    }
    
    public String getLibelle() {
        return libelle;
    }
}
