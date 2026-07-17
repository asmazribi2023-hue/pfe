package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EnseignantRequest {

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire")
    private String prenom;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format email invalide")
    private String email;

    private String telephone;

    // Pas de validation @Size ici car optionnel en modification
    // La validation est faite côté frontend et dans la logique métier
    private String motDePasse; // optional on update

    private String specialite; // Matière enseignée
    private String matricule;
    // grade supprimé
}
