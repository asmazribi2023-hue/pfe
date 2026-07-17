package com.example.EcolePrimaire.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(name = "eleve")
public class EleveEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false)
    private String nom;

    @Column(length = 100, nullable = false)
    private String prenom;

    private LocalDate dateNaissance;

    @Column(length = 500)
    private String adresse;

    private String sexe;

    @Column(unique = true)
    private String matricule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classe_id")
    @JsonIgnore
    private ClasseEntity classe;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "eleve_parent",
        joinColumns = @JoinColumn(name = "eleve_id"),
        inverseJoinColumns = @JoinColumn(name = "parent_id")
    )
    @JsonIgnore
    private List<ParentEntity> parents = new ArrayList<>();
}
