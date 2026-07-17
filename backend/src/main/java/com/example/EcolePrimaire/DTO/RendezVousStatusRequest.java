package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RendezVousStatusRequest {
    @NotBlank(message = "Le statut est obligatoire")
    private String statut;
}
