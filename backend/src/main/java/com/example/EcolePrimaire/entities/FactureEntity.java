package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "factures")
public class FactureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String numeroFacture; // Ex: FAC-2026-001
    
    @Enumerated(EnumType.STRING)
    private TypeFacture type; // SCOLARITE, INSCRIPTION, ACTIVITE, CANTINE, TRANSPORT
    
    private String libelle; // Description du paiement
    private BigDecimal montant;
    
    @Enumerated(EnumType.STRING)
    private StatutFacture statut; // EN_ATTENTE, PAYEE, ANNULEE, EXPIREE
    
    private LocalDate dateEmission;
    private LocalDate dateEcheance;
    private LocalDateTime datePaiement;
    
    private String moisConcerne; // Pour les paiements mensuels (ex: "2026-06")
    private String anneeScolaire; // Ex: "2025-2026"
    
    private boolean recurrent; // Si c'est un paiement récurrent (mensuel)
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "eleve_id")
    private EleveEntity eleve;
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "parent_id")
    private ParentEntity parent;
    
    @OneToOne(mappedBy = "facture", cascade = CascadeType.ALL)
    private TransactionEntity transaction;
    
    private String notes; // Notes additionnelles
}
