package com.example.EcolePrimaire.entities;

public enum MethodePaiement {
    CARTE_BANCAIRE("Carte bancaire"),
    VIREMENT("Virement bancaire"),
    ESPECES("Espèces"),
    CHEQUE("Chèque");
    
    private final String libelle;
    
    MethodePaiement(String libelle) {
        this.libelle = libelle;
    }
    
    public String getLibelle() {
        return libelle;
    }
}
