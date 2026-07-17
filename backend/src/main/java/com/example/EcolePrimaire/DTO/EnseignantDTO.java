package com.example.EcolePrimaire.DTO;

import lombok.Data;

@Data
public class EnseignantDTO {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String specialite; // Matière enseignée
    private String matricule;
    // grade supprimé
    private boolean active;
}
