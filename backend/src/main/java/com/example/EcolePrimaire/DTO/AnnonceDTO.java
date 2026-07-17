package com.example.EcolePrimaire.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AnnonceDTO {
    private Long id;
    private String titre;
    private String contenu;
    private LocalDateTime date;
    private String audience;
    private ClasseInfo classe;
    private AuteurInfo auteur;

    @Data
    public static class ClasseInfo {
        private Long id;
        private String nom;
    }

    @Data
    public static class AuteurInfo {
        private Long id;
        private String nom;
        private String prenom;
        private String role;
    }
}
