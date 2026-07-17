package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.util.List;

@Data
public class ClasseDTO {
    private Long id;
    private String nom;
    private String anneeScalaire;
    private List<EnseignantInfo> enseignants;
    private int eleveCount;

    @Data
    public static class EnseignantInfo {
        private Long id;
        private String nom;
        private String prenom;
    }
}
