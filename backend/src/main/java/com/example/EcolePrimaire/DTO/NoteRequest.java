package com.example.EcolePrimaire.DTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.time.LocalDate;

@Data
public class NoteRequest {
    @NotNull
    private Long eleveId;

    @NotNull
    private Long matiereId;

    @NotNull
    @DecimalMin(value = "0.0", message = "La valeur doit être entre 0 et 20")
    @DecimalMax(value = "20.0", message = "La valeur doit être entre 0 et 20")
    private Float valeur;

    @NotNull
    @Positive(message = "Le coefficient doit être positif")
    private Float coefficient;

    private String type; // CONTROLE, DEVOIR, EXAMEN

    private LocalDate date;
}
