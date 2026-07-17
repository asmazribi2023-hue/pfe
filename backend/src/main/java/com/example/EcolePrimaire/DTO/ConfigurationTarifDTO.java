package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.TypeFacture;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ConfigurationTarifDTO {
    private Long id;
    private TypeFacture type;
    private BigDecimal montantDefaut;
    private String description;
    private boolean actif;
    private String anneeScolaire;
}
