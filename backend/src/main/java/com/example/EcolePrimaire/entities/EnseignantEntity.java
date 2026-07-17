package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "enseignants")
@DiscriminatorValue("ENSEIGNANT")
@Data
@EqualsAndHashCode(callSuper = true)
public class EnseignantEntity extends UserEntity {

    private String specialite;
    private String matricule;
    // grade supprimé - la spécialité correspond maintenant à la matière enseignée
}
