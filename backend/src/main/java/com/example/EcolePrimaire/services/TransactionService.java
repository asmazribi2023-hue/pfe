package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.TransactionDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.repositories.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<TransactionDTO> getAllTransactions() {
        return transactionRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TransactionDTO> getTransactionsByParent(Long parentId) {
        return transactionRepository.findByParentId(parentId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TransactionDTO getTransactionById(Long id) {
        TransactionEntity transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction non trouvée"));
        return convertToDTO(transaction);
    }

    @Transactional(readOnly = true)
    public TransactionDTO getTransactionByFacture(Long factureId) {
        TransactionEntity transaction = transactionRepository.findByFactureId(factureId);
        return transaction != null ? convertToDTO(transaction) : null;
    }

    @Transactional
    public TransactionEntity createTransaction(FactureEntity facture, ParentEntity parent, 
                                              MethodePaiement methodePaiement, String nomTitulaire) {
        TransactionEntity transaction = new TransactionEntity();
        transaction.setNumeroTransaction(generateNumeroTransaction());
        transaction.setFacture(facture);
        transaction.setMontant(facture.getMontant());
        transaction.setStatut(StatutTransaction.EN_COURS);
        transaction.setMethodePaiement(methodePaiement);
        transaction.setDateTransaction(LocalDateTime.now());
        transaction.setNomTitulaire(nomTitulaire);
        transaction.setParent(parent);

        return transactionRepository.save(transaction);
    }

    @Transactional
    public void marquerTransactionReussie(Long transactionId, String referencePaiement, 
                                         String codeAutorisation, String dernierQuatreChiffres) {
        TransactionEntity transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction non trouvée"));
        
        transaction.setStatut(StatutTransaction.REUSSIE);
        transaction.setReferencePaiement(referencePaiement);
        transaction.setCodeAutorisation(codeAutorisation);
        transaction.setDernierQuatreChiffres(dernierQuatreChiffres);
        transactionRepository.save(transaction);
    }

    @Transactional
    public void marquerTransactionEchouee(Long transactionId, String messageErreur) {
        TransactionEntity transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction non trouvée"));
        
        transaction.setStatut(StatutTransaction.ECHOUEE);
        transaction.setMessageErreur(messageErreur);
        transactionRepository.save(transaction);
    }

    private String generateNumeroTransaction() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String timestamp = LocalDateTime.now().format(formatter);
        return String.format("TRX-%s", timestamp);
    }

    private TransactionDTO convertToDTO(TransactionEntity transaction) {
        TransactionDTO dto = new TransactionDTO();
        dto.setId(transaction.getId());
        dto.setNumeroTransaction(transaction.getNumeroTransaction());
        
        if (transaction.getFacture() != null) {
            dto.setFactureId(transaction.getFacture().getId());
            dto.setNumeroFacture(transaction.getFacture().getNumeroFacture());
        }
        
        dto.setMontant(transaction.getMontant());
        dto.setStatut(transaction.getStatut());
        dto.setMethodePaiement(transaction.getMethodePaiement());
        dto.setDateTransaction(transaction.getDateTransaction());
        dto.setDernierQuatreChiffres(transaction.getDernierQuatreChiffres());
        dto.setNomTitulaire(transaction.getNomTitulaire());
        dto.setReferencePaiement(transaction.getReferencePaiement());
        dto.setCodeAutorisation(transaction.getCodeAutorisation());
        dto.setMessageErreur(transaction.getMessageErreur());

        if (transaction.getParent() != null) {
            TransactionDTO.ParentInfo parentInfo = new TransactionDTO.ParentInfo();
            parentInfo.setId(transaction.getParent().getId());
            parentInfo.setNom(transaction.getParent().getNom());
            parentInfo.setPrenom(transaction.getParent().getPrenom());
            parentInfo.setEmail(transaction.getParent().getEmail());
            dto.setParent(parentInfo);
        }

        return dto;
    }
}
