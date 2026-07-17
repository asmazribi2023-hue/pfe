package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.PaiementRequestDTO;
import com.example.EcolePrimaire.DTO.TransactionDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.repositories.FactureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaiementService {

    private final FactureRepository factureRepository;
    private final TransactionService transactionService;
    private final FactureService factureService;
    private final Random random = new Random();

    @Transactional
    public TransactionDTO effectuerPaiement(PaiementRequestDTO request) {
        // Récupérer la facture
        FactureEntity facture = factureRepository.findById(request.getFactureId())
                .orElseThrow(() -> new RuntimeException("Facture non trouvée"));

        // Vérifier que la facture est en attente
        if (facture.getStatut() != StatutFacture.EN_ATTENTE) {
            throw new RuntimeException("Cette facture ne peut pas être payée. Statut: " + facture.getStatut());
        }

        // Créer la transaction
        TransactionEntity transaction = transactionService.createTransaction(
                facture, 
                facture.getParent(), 
                request.getMethodePaiement(),
                request.getNomTitulaire()
        );

        try {
            // Simuler le traitement du paiement (en production, intégrer une vraie passerelle)
            boolean paiementReussi = simulerPaiementBancaire(request);

            if (paiementReussi) {
                // Marquer la transaction comme réussie
                String dernierQuatreChiffres = request.getNumeroCarte() != null && request.getNumeroCarte().length() >= 4
                        ? request.getNumeroCarte().substring(request.getNumeroCarte().length() - 4)
                        : "****";
                
                String referencePaiement = generateReferencePaiement();
                String codeAutorisation = generateCodeAutorisation();

                transactionService.marquerTransactionReussie(
                        transaction.getId(),
                        referencePaiement,
                        codeAutorisation,
                        dernierQuatreChiffres
                );

                // Marquer la facture comme payée
                factureService.marquerFacturePayee(facture.getId(), transaction);

                log.info("Paiement réussi pour la facture {} - Transaction {}", 
                        facture.getNumeroFacture(), transaction.getNumeroTransaction());

                return transactionService.getTransactionById(transaction.getId());
            } else {
                // Marquer la transaction comme échouée
                transactionService.marquerTransactionEchouee(
                        transaction.getId(),
                        "Paiement refusé par la banque"
                );

                log.warn("Paiement échoué pour la facture {}", facture.getNumeroFacture());
                throw new RuntimeException("Paiement refusé par la banque");
            }
        } catch (Exception e) {
            // En cas d'erreur, marquer la transaction comme échouée
            transactionService.marquerTransactionEchouee(
                    transaction.getId(),
                    e.getMessage()
            );
            throw new RuntimeException("Erreur lors du traitement du paiement: " + e.getMessage());
        }
    }

    /**
     * Simulation du paiement bancaire
     * En production, remplacer par l'intégration d'une vraie passerelle de paiement
     * (Stripe, PayZone, CMI, etc.)
     */
    private boolean simulerPaiementBancaire(PaiementRequestDTO request) {
        // Simuler un délai de traitement
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Simuler un taux de succès de 90%
        return random.nextInt(100) < 90;
    }

    private String generateReferencePaiement() {
        return String.format("REF-%d", System.currentTimeMillis());
    }

    private String generateCodeAutorisation() {
        return String.format("AUTH-%06d", random.nextInt(999999));
    }
}
