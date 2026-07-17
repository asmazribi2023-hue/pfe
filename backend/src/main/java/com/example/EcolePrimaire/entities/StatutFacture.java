package com.example.EcolePrimaire.entities;

public enum StatutFacture {
    EN_ATTENTE("En attente de paiement"),
    PAYEE("Payée"),
    ANNULEE("Annulée"),
    EXPIREE("Expirée");
    
    private final String libelle;
    
    StatutFacture(String libelle) {
        this.libelle = libelle;
    }
    
    public String getLibelle() {
        return libelle;
    }
}
