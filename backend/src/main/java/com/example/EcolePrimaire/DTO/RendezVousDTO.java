package com.example.EcolePrimaire.DTO;

import lombok.Data;

import java.time.LocalDate;

@Data
public class RendezVousDTO {
    private Long id;
    private LocalDate date;
    private String heure;
    private String statut;
    private ParentInfo parent;
    private EnseignantInfo enseignant;

    @Data
    public static class ParentInfo {
        private Long id;
        private String nom;
        private String prenom;
    }

    @Data
    public static class EnseignantInfo {
        private Long id;
        private String nom;
        private String prenom;
    }
}
