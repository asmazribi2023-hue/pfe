package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.MethodePaiement;
import lombok.Data;

@Data
public class PaiementRequestDTO {
    private Long factureId;
    private MethodePaiement methodePaiement;
    
    // Informations carte bancaire (simulées pour développement)
    private String numeroCarte;
    private String nomTitulaire;
    private String dateExpiration;
    private String cvv;
}
