package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.StatutFacture;
import com.example.EcolePrimaire.entities.TypeFacture;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class FactureDTO {
    private Long id;
    private String numeroFacture;
    private TypeFacture type;
    private String libelle;
    private BigDecimal montant;
    private StatutFacture statut;
    private LocalDate dateEmission;
    private LocalDate dateEcheance;
    private LocalDateTime datePaiement;
    private String moisConcerne;
    private String anneeScolaire;
    private boolean recurrent;
    private EleveInfo eleve;
    private ParentInfo parent;
    private TransactionInfo transaction;
    private String notes;

    @Data
    public static class EleveInfo {
        private Long id;
        private String nom;
        private String prenom;
    }

    @Data
    public static class ParentInfo {
        private Long id;
        private String nom;
        private String prenom;
        private String email;
    }

    @Data
    public static class TransactionInfo {
        private Long id;
        private String numeroTransaction;
        private String statut;
    }
}
