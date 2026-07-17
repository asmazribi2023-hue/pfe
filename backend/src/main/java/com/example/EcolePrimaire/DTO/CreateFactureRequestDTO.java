package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.TypeFacture;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateFactureRequestDTO {
    private TypeFacture type;
    private String libelle;
    private BigDecimal montant;
    private LocalDate dateEcheance;
    private String moisConcerne;
    private String anneeScolaire;
    private boolean recurrent;
    private Long eleveId;
    private Long parentId;
    private String notes;
}
