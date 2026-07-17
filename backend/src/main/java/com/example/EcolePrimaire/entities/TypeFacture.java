package com.example.EcolePrimaire.entities;

public enum TypeFacture {
    SCOLARITE_MENSUELLE("Frais de scolarité mensuelle"),
    INSCRIPTION_ANNUELLE("Frais d'inscription annuelle"),
    ACTIVITE_EXTRA("Activités extra-scolaires"),
    CANTINE("Cantine"),
    TRANSPORT("Transport");
    
    private final String libelle;
    
    TypeFacture(String libelle) {
        this.libelle = libelle;
    }
    
    public String getLibelle() {
        return libelle;
    }
}
