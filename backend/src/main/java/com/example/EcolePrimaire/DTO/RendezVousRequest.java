package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RendezVousRequest {
    @NotNull(message = "La date est obligatoire")
    private LocalDate date;

    @NotBlank(message = "L'heure est obligatoire")
    private String heure;

    @NotNull(message = "L'enseignant est obligatoire")
    private Long enseignantId;
}
