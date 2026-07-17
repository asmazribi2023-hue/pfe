package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.util.List;

@Data
public class ClasseDetailDTO {
    private Long id;
    private String nom;
    private String anneeScalaire;
    private List<ClasseDTO.EnseignantInfo> enseignants;
    private int eleveCount;
    private List<EleveDTO> eleves;
}
