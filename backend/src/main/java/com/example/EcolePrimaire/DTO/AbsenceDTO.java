package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.time.LocalDate;

@Data
public class AbsenceDTO {
    private Long id;
    private LocalDate date;
    private String seance;
    private String motif;
    private EleveInfo eleve;
    private ClasseInfo classe;

    @Data
    public static class EleveInfo {
        private Long id;
        private String nom;
        private String prenom;
    }

    @Data
    public static class ClasseInfo {
        private Long id;
        private String nom;
    }
}
