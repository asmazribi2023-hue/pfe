package com.example.EcolePrimaire.DTO;

import lombok.Data;

@Data
public class SlotDTO {
    private Long id;
    private String jour;
    private String heureDebut;
    private String heureFin;
    private String salle;
    private ClasseInfo classe;
    private MatiereInfo matiere;
    private EnseignantInfo enseignant;

    @Data
    public static class ClasseInfo { private Long id; private String nom; }
    @Data
    public static class MatiereInfo { private Long id; private String nom; }
    @Data
    public static class EnseignantInfo { private Long id; private String nom; private String prenom; }
}
