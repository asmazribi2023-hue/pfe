package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.TravailDemandeDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.repositories.*;
import com.example.EcolePrimaire.repository.ClasseRepository;
import com.example.EcolePrimaire.repository.EnseignantRepository;
import com.example.EcolePrimaire.repository.MatiereRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TravailDemandeService {

    private final TravailDemandeRepository travailDemandeRepository;
    private final ClasseRepository classeRepository;
    private final MatiereRepository matiereRepository;
    private final EnseignantRepository enseignantRepository;
    private final UserRepository userRepository;

    public TravailDemandeService(
            TravailDemandeRepository travailDemandeRepository,
            ClasseRepository classeRepository,
            MatiereRepository matiereRepository,
            EnseignantRepository enseignantRepository,
            UserRepository userRepository
    ) {
        this.travailDemandeRepository = travailDemandeRepository;
        this.classeRepository = classeRepository;
        this.matiereRepository = matiereRepository;
        this.enseignantRepository = enseignantRepository;
        this.userRepository = userRepository;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CRÉATION
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional
    public TravailDemandeDTO create(
            String titre,
            String description,
            LocalDate date,
            Long classeId,
            Long matiereId,
            Authentication auth
    ) {
        TravailDemandeEntity entity = new TravailDemandeEntity();
        entity.setTitre(titre);
        entity.setDescription(description);
        entity.setDate(date);

        if (classeId != null) {
            ClasseEntity classe = classeRepository.findById(classeId)
                    .orElseThrow(() -> new RuntimeException("Classe introuvable"));
            entity.setClasse(classe);
        }

        if (matiereId != null) {
            MatiereEntity matiere = matiereRepository.findById(matiereId)
                    .orElseThrow(() -> new RuntimeException("Matière introuvable"));
            entity.setMatiere(matiere);
        }

        // Récupérer l'enseignant connecté si c'est un enseignant
        String email = auth.getName();
        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
        
        if (user instanceof EnseignantEntity) {
            entity.setEnseignant((EnseignantEntity) user);
        }

        TravailDemandeEntity saved = travailDemandeRepository.save(entity);
        return toDTO(saved);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODIFICATION
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional
    public TravailDemandeDTO update(
            Long id,
            String titre,
            String description,
            LocalDate date,
            Long classeId,
            Long matiereId
    ) {
        TravailDemandeEntity entity = travailDemandeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Travail demandé introuvable"));

        entity.setTitre(titre);
        entity.setDescription(description);
        entity.setDate(date);

        if (classeId != null) {
            ClasseEntity classe = classeRepository.findById(classeId)
                    .orElseThrow(() -> new RuntimeException("Classe introuvable"));
            entity.setClasse(classe);
        }

        if (matiereId != null) {
            MatiereEntity matiere = matiereRepository.findById(matiereId)
                    .orElseThrow(() -> new RuntimeException("Matière introuvable"));
            entity.setMatiere(matiere);
        }

        TravailDemandeEntity updated = travailDemandeRepository.save(entity);
        return toDTO(updated);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // SUPPRESSION
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional
    public void delete(Long id) {
        if (!travailDemandeRepository.existsById(id)) {
            throw new RuntimeException("Travail demandé introuvable");
        }
        travailDemandeRepository.deleteById(id);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CONSULTATION
    // ═══════════════════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<TravailDemandeDTO> findAll(Long classeId, LocalDate date, Authentication auth) {
        try {
            System.out.println("=== findAll called with classeId=" + classeId + ", date=" + date);
            
            List<TravailDemandeEntity> entities;

            if (classeId != null && date != null) {
                entities = travailDemandeRepository.findByClasseIdAndDate(classeId, date);
            } else if (classeId != null) {
                entities = travailDemandeRepository.findByClasseId(classeId);
            } else {
                entities = travailDemandeRepository.findAll();
            }

            System.out.println("=== Found " + entities.size() + " entities");
            
            // Filtrer par enseignant si c'est un enseignant connecté
            if (auth != null) {
                String email = auth.getName();
                UserEntity user = userRepository.findByEmail(email).orElse(null);
                
                if (user instanceof EnseignantEntity) {
                    EnseignantEntity enseignant = (EnseignantEntity) user;
                    Long enseignantId = enseignant.getId();
                    System.out.println("=== Filtering for enseignant ID: " + enseignantId);
                    
                    // Filtrer uniquement les travaux créés par cet enseignant
                    entities = entities.stream()
                            .filter(e -> e.getEnseignant() != null && e.getEnseignant().getId().equals(enseignantId))
                            .collect(Collectors.toList());
                    
                    System.out.println("=== After filter: " + entities.size() + " entities");
                }
            }
            
            List<TravailDemandeDTO> dtos = entities.stream().map(this::toDTO).collect(Collectors.toList());
            
            System.out.println("=== Converted to " + dtos.size() + " DTOs");
            
            return dtos;
        } catch (Exception e) {
            System.err.println("=== ERROR in findAll: " + e.getClass().getName() + " - " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Erreur lors de la récupération des travaux demandés", e);
        }
    }

    @Transactional(readOnly = true)
    public TravailDemandeDTO findById(Long id) {
        TravailDemandeEntity entity = travailDemandeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Travail demandé introuvable"));
        return toDTO(entity);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CONVERSION DTO
    // ═══════════════════════════════════════════════════════════════════════════

    private TravailDemandeDTO toDTO(TravailDemandeEntity entity) {
        TravailDemandeDTO dto = new TravailDemandeDTO();
        dto.setId(entity.getId());
        dto.setTitre(entity.getTitre());
        dto.setDescription(entity.getDescription());
        dto.setDate(entity.getDate());

        try {
            if (entity.getClasse() != null) {
                TravailDemandeDTO.ClasseInfo classeInfo = new TravailDemandeDTO.ClasseInfo();
                classeInfo.setId(entity.getClasse().getId());
                classeInfo.setNom(entity.getClasse().getNom());
                dto.setClasse(classeInfo);
            }
        } catch (Exception e) {
            System.err.println("Erreur lors de la conversion de la classe: " + e.getMessage());
        }

        try {
            if (entity.getMatiere() != null) {
                TravailDemandeDTO.MatiereInfo matiereInfo = new TravailDemandeDTO.MatiereInfo();
                matiereInfo.setId(entity.getMatiere().getId());
                matiereInfo.setNom(entity.getMatiere().getNom());
                dto.setMatiere(matiereInfo);
            }
        } catch (Exception e) {
            System.err.println("Erreur lors de la conversion de la matière: " + e.getMessage());
        }

        try {
            if (entity.getEnseignant() != null) {
                TravailDemandeDTO.EnseignantInfo enseignantInfo = new TravailDemandeDTO.EnseignantInfo();
                enseignantInfo.setId(entity.getEnseignant().getId());
                enseignantInfo.setNom(entity.getEnseignant().getNom());
                enseignantInfo.setPrenom(entity.getEnseignant().getPrenom());
                dto.setEnseignant(enseignantInfo);
            }
        } catch (Exception e) {
            System.err.println("Erreur lors de la conversion de l'enseignant: " + e.getMessage());
        }

        return dto;
    }
}
