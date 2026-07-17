package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Data
@Table(name = "configuration_tarifs")
public class ConfigurationTarifEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(unique = true)
    private TypeFacture type;
    
    private BigDecimal montantDefaut;
    private String description;
    private boolean actif;
    
    private String anneeScolaire; // Ex: "2025-2026"
}
