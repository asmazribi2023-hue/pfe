package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AnnonceRequest {
    @NotBlank(message = "Le titre est obligatoire")
    private String titre;

    @NotBlank(message = "Le contenu est obligatoire")
    private String contenu;

    @NotBlank(message = "L'audience est obligatoire")
    private String audience; // ENSEIGNANT or PARENT

    private Long classeId;
}
