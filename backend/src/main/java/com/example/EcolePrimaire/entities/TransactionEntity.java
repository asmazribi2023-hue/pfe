package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "transactions")
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String numeroTransaction; // Ex: TRX-2026-001
    
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "facture_id")
    private FactureEntity facture;
    
    private BigDecimal montant;
    
    @Enumerated(EnumType.STRING)
    private StatutTransaction statut; // EN_COURS, REUSSIE, ECHOUEE, ANNULEE
    
    @Enumerated(EnumType.STRING)
    private MethodePaiement methodePaiement; // CARTE_BANCAIRE, VIREMENT, ESPECES, CHEQUE
    
    private LocalDateTime dateTransaction;
    
    // Informations de paiement (cryptées si carte bancaire)
    private String dernierQuatreChiffres; // 4 derniers chiffres de la carte
    private String nomTitulaire;
    
    // Informations de la passerelle de paiement
    private String referencePaiement; // Référence de la banque/passerelle
    private String codeAutorisation;
    
    private String messageErreur; // En cas d'échec
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "parent_id")
    private ParentEntity parent;
}
