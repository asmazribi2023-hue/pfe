package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MatiereDTO {
    private Long id;

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;
}
