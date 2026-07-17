package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.CreateFactureRequestDTO;
import com.example.EcolePrimaire.DTO.FactureDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repositories.FactureRepository;
import com.example.EcolePrimaire.repository.ParentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FactureService {

    private final FactureRepository factureRepository;
    private final EleveRepository eleveRepository;
    private final ParentRepository parentRepository;

    @Transactional(readOnly = true)
    public List<FactureDTO> getAllFactures() {
        return factureRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FactureDTO> getFacturesByParent(Long parentId) {
        return factureRepository.findByParentId(parentId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FactureDTO> getFacturesByEleve(Long eleveId) {
        return factureRepository.findByEleveId(eleveId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FactureDTO> getFacturesEnAttente(Long parentId) {
        return factureRepository.findByParentIdAndStatut(parentId, StatutFacture.EN_ATTENTE).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FactureDTO getFactureById(Long id) {
        FactureEntity facture = factureRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée avec l'ID: " + id));
        return convertToDTO(facture);
    }

    @Transactional
    public FactureDTO createFacture(CreateFactureRequestDTO request) {
        EleveEntity eleve = eleveRepository.findById(request.getEleveId())
                .orElseThrow(() -> new RuntimeException("Élève non trouvé"));
        
        ParentEntity parent = parentRepository.findById(request.getParentId())
                .orElseThrow(() -> new RuntimeException("Parent non trouvé"));

        FactureEntity facture = new FactureEntity();
        facture.setNumeroFacture(generateNumeroFacture());
        facture.setType(request.getType());
        facture.setLibelle(request.getLibelle());
        facture.setMontant(request.getMontant());
        facture.setStatut(StatutFacture.EN_ATTENTE);
        facture.setDateEmission(LocalDate.now());
        facture.setDateEcheance(request.getDateEcheance());
        facture.setMoisConcerne(request.getMoisConcerne());
        facture.setAnneeScolaire(request.getAnneeScolaire());
        facture.setRecurrent(request.isRecurrent());
        facture.setEleve(eleve);
        facture.setParent(parent);
        facture.setNotes(request.getNotes());

        FactureEntity saved = factureRepository.save(facture);
        return convertToDTO(saved);
    }

    @Transactional
    public void marquerFacturePayee(Long factureId, TransactionEntity transaction) {
        FactureEntity facture = factureRepository.findById(factureId)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée"));
        
        facture.setStatut(StatutFacture.PAYEE);
        facture.setDatePaiement(LocalDateTime.now());
        facture.setTransaction(transaction);
        factureRepository.save(facture);
    }

    @Transactional
    public void annulerFacture(Long factureId) {
        FactureEntity facture = factureRepository.findById(factureId)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée"));
        
        facture.setStatut(StatutFacture.ANNULEE);
        factureRepository.save(facture);
    }

    @Transactional
    public void verifierFacturesExpirees() {
        LocalDate today = LocalDate.now();
        List<FactureEntity> facturesEnAttente = factureRepository.findByStatut(StatutFacture.EN_ATTENTE);
        
        for (FactureEntity facture : facturesEnAttente) {
            if (facture.getDateEcheance() != null && facture.getDateEcheance().isBefore(today)) {
                facture.setStatut(StatutFacture.EXPIREE);
                factureRepository.save(facture);
            }
        }
    }

    private String generateNumeroFacture() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        String date = LocalDate.now().format(formatter);
        long count = factureRepository.count() + 1;
        return String.format("FAC-%s-%04d", date, count);
    }

    private FactureDTO convertToDTO(FactureEntity facture) {
        FactureDTO dto = new FactureDTO();
        dto.setId(facture.getId());
        dto.setNumeroFacture(facture.getNumeroFacture());
        dto.setType(facture.getType());
        dto.setLibelle(facture.getLibelle());
        dto.setMontant(facture.getMontant());
        dto.setStatut(facture.getStatut());
        dto.setDateEmission(facture.getDateEmission());
        dto.setDateEcheance(facture.getDateEcheance());
        dto.setDatePaiement(facture.getDatePaiement());
        dto.setMoisConcerne(facture.getMoisConcerne());
        dto.setAnneeScolaire(facture.getAnneeScolaire());
        dto.setRecurrent(facture.isRecurrent());
        dto.setNotes(facture.getNotes());

        if (facture.getEleve() != null) {
            FactureDTO.EleveInfo eleveInfo = new FactureDTO.EleveInfo();
            eleveInfo.setId(facture.getEleve().getId());
            eleveInfo.setNom(facture.getEleve().getNom());
            eleveInfo.setPrenom(facture.getEleve().getPrenom());
            dto.setEleve(eleveInfo);
        }

        if (facture.getParent() != null) {
            FactureDTO.ParentInfo parentInfo = new FactureDTO.ParentInfo();
            parentInfo.setId(facture.getParent().getId());
            parentInfo.setNom(facture.getParent().getNom());
            parentInfo.setPrenom(facture.getParent().getPrenom());
            parentInfo.setEmail(facture.getParent().getEmail());
            dto.setParent(parentInfo);
        }

        if (facture.getTransaction() != null) {
            FactureDTO.TransactionInfo transactionInfo = new FactureDTO.TransactionInfo();
            transactionInfo.setId(facture.getTransaction().getId());
            transactionInfo.setNumeroTransaction(facture.getTransaction().getNumeroTransaction());
            transactionInfo.setStatut(facture.getTransaction().getStatut().toString());
            dto.setTransaction(transactionInfo);
        }

        return dto;
    }
}
