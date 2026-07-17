package com.example.EcolePrimaire.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(name = "classe")
public class ClasseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    private String anneeScalaire;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "classe_enseignant",
        joinColumns = @JoinColumn(name = "classe_id"),
        inverseJoinColumns = @JoinColumn(name = "enseignant_id")
    )
    @JsonIgnore
    private List<EnseignantEntity> enseignants = new ArrayList<>();

    @Transient
    public EnseignantEntity getEnseignantPrincipal() {
        return (enseignants != null && !enseignants.isEmpty()) ? enseignants.get(0) : null;
    }

    @Transient
    public boolean hasEnseignant(Long enseignantId) {
        if (enseignants == null || enseignantId == null) return false;
        return enseignants.stream().anyMatch(e -> enseignantId.equals(e.getId()));
    }

    @OneToMany(mappedBy = "classe")
    @JsonIgnore
    private List<EleveEntity> eleves;

    @OneToMany(mappedBy = "classe")
    @JsonIgnore
    private List<DevoirEntity> emploisDedevoirs;

    @OneToMany(mappedBy = "classe")
    @JsonIgnore
    private List<EmploiDeTempsEntity> EmploiDeTemps;
}
