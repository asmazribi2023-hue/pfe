package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.util.List;

@Data
public class ParentDTO {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private boolean active;
    private List<EnfantInfo> enfants;

    @Data
    public static class EnfantInfo {
        private Long id;
        private String nom;
        private String prenom;
        private String classe;
    }
}
