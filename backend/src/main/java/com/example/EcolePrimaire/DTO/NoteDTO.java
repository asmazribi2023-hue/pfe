package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.time.LocalDate;

@Data
public class NoteDTO {
    private Long id;
    private Float valeur;
    private String type;
    private Float coefficient;
    private LocalDate date;
    private EleveInfo eleve;
    private MatiereInfo matiere;
    private EnseignantInfo enseignant;

    @Data
    public static class EleveInfo {
        private Long id;
        private String nom;
        private String prenom;
    }

    @Data
    public static class MatiereInfo {
        private Long id;
        private String nom;
    }

    @Data
    public static class EnseignantInfo {
        private Long id;
        private String nom;
        private String prenom;
    }
}
