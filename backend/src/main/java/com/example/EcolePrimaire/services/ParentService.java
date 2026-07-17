package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.EleveDTO;
import com.example.EcolePrimaire.DTO.ParentDTO;
import com.example.EcolePrimaire.DTO.ParentRequest;
import com.example.EcolePrimaire.entities.EleveEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.exception.DuplicateEmailException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.ParentRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ParentService {

    private final ParentRepository parentRepository;
    private final EleveRepository eleveRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    public ParentService(ParentRepository parentRepository,
                         EleveRepository eleveRepository,
                         UserRepository userRepository,
                         PasswordEncoder passwordEncoder,
                         EntityManager entityManager) {
        this.parentRepository = parentRepository;
        this.eleveRepository = eleveRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<ParentDTO> findAll(String search, Authentication auth) {
        UserEntity currentUser = getCurrentUser(auth);
        String role = normalizeRole(currentUser.getRole());

        List<ParentEntity> all = parentRepository.findAll();
        if ("ENSEIGNANT".equals(role)) {
            all = all.stream()
                .filter(p -> isTeacherLinkedToParent(currentUser.getId(), p))
                .collect(Collectors.toList());
        } else if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }

        if (search != null && !search.isBlank()) {
            String q = search.toLowerCase();
            all = all.stream()
                .filter(p -> (p.getNom() != null && p.getNom().toLowerCase().contains(q))
                    || (p.getPrenom() != null && p.getPrenom().toLowerCase().contains(q))
                    || (p.getEmail() != null && p.getEmail().toLowerCase().contains(q)))
                .collect(Collectors.toList());
        }
        return all.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ParentDTO findById(Long id, Authentication auth) {
        ParentEntity parent = parentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + id));

        UserEntity currentUser = getCurrentUser(auth);
        String role = normalizeRole(currentUser.getRole());
        if ("ENSEIGNANT".equals(role) && !isTeacherLinkedToParent(currentUser.getId(), parent)) {
            throw new AccessDeniedException("Accès non autorisé");
        }
        if (!"ADMIN".equals(role) && !"ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }

        return toDTO(parent);
    }

    public ParentDTO create(ParentRequest req) {
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new DuplicateEmailException();
        }
        if (req.getMotDePasse() == null || req.getMotDePasse().trim().length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères");
        }
        ParentEntity p = new ParentEntity();
        p.setNom(req.getNom());
        p.setPrenom(req.getPrenom());
        p.setEmail(req.getEmail());
        p.setTelephone(req.getTelephone());
        p.setMotDePasse(passwordEncoder.encode(req.getMotDePasse()));
        p.setRole("PARENT");
        p.setActive(true);
        return toDTO(parentRepository.save(p));
    }

    public ParentDTO update(Long id, ParentRequest req) {
        ParentEntity p = parentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + id));

        userRepository.findByEmail(req.getEmail()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) throw new DuplicateEmailException();
        });

        p.setNom(req.getNom());
        p.setPrenom(req.getPrenom());
        p.setEmail(req.getEmail());
        p.setTelephone(req.getTelephone());
        if (req.getMotDePasse() != null && !req.getMotDePasse().isBlank()) {
            p.setMotDePasse(passwordEncoder.encode(req.getMotDePasse()));
        }
        return toDTO(parentRepository.save(p));
    }

    @Transactional
    public void delete(Long id) {
        ParentEntity parent = parentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + id));
        
        try {
            // Clear all relations first
            clearParentRelations(id);
            
            // Flush to ensure all SQL is executed
            entityManager.flush();
            
            // Delete the parent
            parentRepository.delete(parent);
            parentRepository.flush();
            
        } catch (Exception ex) {
            throw new RuntimeException("Erreur lors de la suppression du parent: " + ex.getMessage(), ex);
        }
    }

    public ParentDTO toggleStatus(Long id, boolean active) {
        ParentEntity p = parentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + id));
        p.setActive(active);
        return toDTO(parentRepository.save(p));
    }

    @Transactional
    public void affecterEleveAParent(Long parentId, Long eleveId) {
        ParentEntity parent = parentRepository.findById(parentId)
            .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + parentId));
        EleveEntity eleve = eleveRepository.findById(eleveId)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
        if (!eleve.getParents().contains(parent)) {
            eleve.getParents().add(parent);
            eleveRepository.save(eleve);
        }
    }

    @Transactional
    public void retirerEleveDeParent(Long parentId, Long eleveId) {
        if (!parentRepository.existsById(parentId)) {
            throw new ResourceNotFoundException("Parent non trouvé: " + parentId);
        }
        EleveEntity eleve = eleveRepository.findById(eleveId)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
        boolean removed = eleve.getParents().removeIf(p -> p.getId().equals(parentId));
        if (removed) {
            eleveRepository.save(eleve);
        }
    }

    @Transactional(readOnly = true)
    public List<EleveDTO> getEnfantsByParentId(Long parentId, Authentication auth) {
        checkParentReadAccess(parentId, auth);
        ParentEntity parent = parentRepository.findById(parentId)
            .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + parentId));
        return eleveRepository.findByParentsContaining(parent).stream()
            .map(this::toEleveDTO)
            .collect(Collectors.toList());
    }

    private ParentDTO toDTO(ParentEntity p) {
        ParentDTO dto = new ParentDTO();
        dto.setId(p.getId());
        dto.setNom(p.getNom());
        dto.setPrenom(p.getPrenom());
        dto.setEmail(p.getEmail());
        dto.setTelephone(p.getTelephone());
        dto.setActive(p.isActive());

        List<EleveEntity> enfants = eleveRepository.findByParentsContaining(p);
        dto.setEnfants(enfants.stream().map(e -> {
            ParentDTO.EnfantInfo info = new ParentDTO.EnfantInfo();
            info.setId(e.getId());
            info.setNom(e.getNom());
            info.setPrenom(e.getPrenom());
            info.setClasse(e.getClasse() != null ? e.getClasse().getNom() : null);
            return info;
        }).collect(Collectors.toList()));

        return dto;
    }

    private void checkParentReadAccess(Long parentId, Authentication auth) {
        if (auth == null) {
            throw new AccessDeniedException("Accès refusé");
        }

        UserEntity currentUser = getCurrentUser(auth);

        String role = normalizeRole(currentUser.getRole());
        if ("ADMIN".equals(role)) {
            return;
        }
        if ("PARENT".equals(role) && currentUser.getId().equals(parentId)) {
            return;
        }
        throw new AccessDeniedException("Vous n'êtes pas autorisé à consulter ces informations");
    }

    private UserEntity getCurrentUser(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new AccessDeniedException("Accès refusé");
        }
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return "";
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            return normalized.substring("ROLE_".length());
        }
        return normalized;
    }

    private boolean isTeacherLinkedToParent(Long teacherId, ParentEntity parent) {
        return eleveRepository.findByParentsContaining(parent).stream()
            .anyMatch(e -> e.getClasse() != null
                && e.getClasse().hasEnseignant(teacherId));
    }

    private void clearParentRelations(Long parentId) {
        // Ordre important: supprimer les dépendances dans le bon ordre
        
        // 1. Supprimer les rendez-vous
        executeNative("DELETE FROM rendez_vous WHERE parent_id = :userId", parentId);
        
        // 2. Supprimer les messages
        executeNative("DELETE FROM message WHERE expediteur_id = :userId OR destinataire_id = :userId", parentId);
        
        // 3. Supprimer les annonces
        executeNative("DELETE FROM annonces WHERE auteur_id = :userId", parentId);
        
        // 4. Supprimer la relation parent-élève
        executeNative("DELETE FROM eleve_parent WHERE parent_id = :userId", parentId);
        
        // 5. Supprimer les tokens de réinitialisation
        executeNative("DELETE FROM password_reset_token WHERE user_id = :userId", parentId);
        
        // Note: user_role table doesn't exist in this database structure
    }

    private void executeNative(String sql, Long parentId) {
        try {
            int updated = entityManager.createNativeQuery(sql)
                .setParameter("userId", parentId)
                .executeUpdate();
            System.out.println("✅ Executed: " + sql.substring(0, Math.min(50, sql.length())) + "... (affected: " + updated + " rows)");
        } catch (RuntimeException e) {
            // Ignore when legacy table is absent in a specific environment.
            System.out.println("⚠️ Ignored error for: " + sql.substring(0, Math.min(50, sql.length())) + "... - " + e.getMessage());
        }
    }

    private EleveDTO toEleveDTO(EleveEntity eleve) {
        EleveDTO dto = new EleveDTO();
        dto.setId(eleve.getId());
        dto.setNom(eleve.getNom());
        dto.setPrenom(eleve.getPrenom());
        dto.setDateNaissance(eleve.getDateNaissance());
        dto.setSexe(eleve.getSexe());
        dto.setAdresse(eleve.getAdresse());
        if (eleve.getClasse() != null) {
            EleveDTO.ClasseInfo classeInfo = new EleveDTO.ClasseInfo();
            classeInfo.setId(eleve.getClasse().getId());
            classeInfo.setNom(eleve.getClasse().getNom());
            dto.setClasse(classeInfo);
        }
        return dto;
    }
}
