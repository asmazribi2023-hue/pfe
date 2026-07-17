package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class EleveDetailDTO {
    private Long id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String sexe;
    private String adresse;
    private String matricule;
    private EleveDTO.ClasseInfo classe;
    private List<EleveDTO.ParentInfo> parents;
    private List<NoteDTO> lastNotes;
    private long absenceCount;

    @Data
    public static class NoteDTO {
        private Long id;
        private Float valeur;
        private String type;
        private Float coefficient;
        private LocalDate date;
        private String matiere;
    }
}
