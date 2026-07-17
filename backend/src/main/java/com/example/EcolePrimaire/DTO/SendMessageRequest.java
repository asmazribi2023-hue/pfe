package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SendMessageRequest {
    @NotNull(message = "Le destinataire est obligatoire")
    private Long destinataireId;

    @NotBlank(message = "Le contenu est obligatoire")
    private String contenu;
}
