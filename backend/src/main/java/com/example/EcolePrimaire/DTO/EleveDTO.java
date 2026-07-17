package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class EleveDTO {
    private Long id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String sexe;
    private String adresse;
    private String matricule;
    private ClasseInfo classe;
    private List<ParentInfo> parents;

    @Data
    public static class ClasseInfo {
        private Long id;
        private String nom;
    }

    @Data
    public static class ParentInfo {
        private Long id;
        private String nom;
        private String prenom;
    }
}
