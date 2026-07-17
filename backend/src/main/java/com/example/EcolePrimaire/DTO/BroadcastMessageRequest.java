package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BroadcastMessageRequest {
    @NotNull(message = "La classe est obligatoire")
    private Long classeId;

    @NotBlank(message = "Le contenu est obligatoire")
    private String contenu;
}
