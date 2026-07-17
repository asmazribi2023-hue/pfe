package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.time.LocalDate;

@Data
public class TravailDemandeDTO {
    private Long id;
    private String titre;
    private String description;
    private LocalDate date;
    private ClasseInfo classe;
    private MatiereInfo matiere;
    private EnseignantInfo enseignant;

    @Data
    public static class ClasseInfo { 
        private Long id; 
        private String nom; 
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
