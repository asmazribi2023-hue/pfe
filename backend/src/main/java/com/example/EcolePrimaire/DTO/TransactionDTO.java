package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.MethodePaiement;
import com.example.EcolePrimaire.entities.StatutTransaction;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TransactionDTO {
    private Long id;
    private String numeroTransaction;
    private Long factureId;
    private String numeroFacture;
    private BigDecimal montant;
    private StatutTransaction statut;
    private MethodePaiement methodePaiement;
    private LocalDateTime dateTransaction;
    private String dernierQuatreChiffres;
    private String nomTitulaire;
    private String referencePaiement;
    private String codeAutorisation;
    private String messageErreur;
    private ParentInfo parent;

    @Data
    public static class ParentInfo {
        private Long id;
        private String nom;
        private String prenom;
        private String email;
    }
}
