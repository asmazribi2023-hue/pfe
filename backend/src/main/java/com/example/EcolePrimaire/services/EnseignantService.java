package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.EnseignantDTO;
import com.example.EcolePrimaire.DTO.EnseignantRequest;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.exception.DuplicateEmailException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.EnseignantRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EnseignantService {

    private final EnseignantRepository enseignantRepository;
    private final EleveRepository eleveRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    public EnseignantService(EnseignantRepository enseignantRepository,
                              EleveRepository eleveRepository,
                              UserRepository userRepository,
                              PasswordEncoder passwordEncoder,
                              EntityManager entityManager) {
        this.enseignantRepository = enseignantRepository;
        this.eleveRepository = eleveRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<EnseignantDTO> findAll(String search, Authentication auth) {
        UserEntity currentUser = getCurrentUser(auth);
        String role = normalizeRole(currentUser.getRole());

        List<EnseignantEntity> all = enseignantRepository.findAll();
        if ("PARENT".equals(role)) {
            if (!(currentUser instanceof ParentEntity parent)) {
                throw new AccessDeniedException("Utilisateur parent requis");
            }
            Set<Long> linkedTeacherIds = eleveRepository.findByParentsContaining(parent).stream()
                .filter(e -> e.getClasse() != null)
                .flatMap(e -> e.getClasse().getEnseignants().stream())
                .map(ens -> ens.getId())
                .collect(Collectors.toSet());
            all = all.stream()
                .filter(e -> linkedTeacherIds.contains(e.getId()))
                .collect(Collectors.toList());
        } else if (!"ADMIN".equals(role) && !"ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }

        if (search != null && !search.isBlank()) {
            String q = search.toLowerCase();
            all = all.stream()
                .filter(e -> (e.getNom() != null && e.getNom().toLowerCase().contains(q))
                    || (e.getPrenom() != null && e.getPrenom().toLowerCase().contains(q))
                    || (e.getEmail() != null && e.getEmail().toLowerCase().contains(q)))
                .collect(Collectors.toList());
        }
        return all.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EnseignantDTO findById(Long id, Authentication auth) {
        EnseignantEntity enseignant = enseignantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + id));

        UserEntity currentUser = getCurrentUser(auth);
        String role = normalizeRole(currentUser.getRole());
        if ("PARENT".equals(role)) {
            if (!(currentUser instanceof ParentEntity parent)) {
                throw new AccessDeniedException("Utilisateur parent requis");
            }
            boolean linked = eleveRepository.findByParentsContaining(parent).stream()
                .anyMatch(e -> e.getClasse() != null
                    && e.getClasse().hasEnseignant(id));
            if (!linked) {
                throw new AccessDeniedException("Accès non autorisé");
            }
        } else if (!"ADMIN".equals(role) && !"ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }

        return toDTO(enseignant);
    }

    public EnseignantDTO create(EnseignantRequest req) {
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new DuplicateEmailException();
        }
        if (req.getMotDePasse() == null || req.getMotDePasse().trim().length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères");
        }
        EnseignantEntity e = new EnseignantEntity();
        e.setNom(req.getNom());
        e.setPrenom(req.getPrenom());
        e.setEmail(req.getEmail());
        e.setTelephone(req.getTelephone());
        e.setMotDePasse(passwordEncoder.encode(req.getMotDePasse()));
        e.setSpecialite(req.getSpecialite());
        e.setMatricule(req.getMatricule());
        // grade supprimé
        e.setRole("ENSEIGNANT");
        e.setActive(true);
        return toDTO(enseignantRepository.save(e));
    }

    public EnseignantDTO update(Long id, EnseignantRequest req) {
        EnseignantEntity e = enseignantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + id));

        userRepository.findByEmail(req.getEmail()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) throw new DuplicateEmailException();
        });

        e.setNom(req.getNom());
        e.setPrenom(req.getPrenom());
        e.setEmail(req.getEmail());
        e.setTelephone(req.getTelephone());
        e.setSpecialite(req.getSpecialite());
        e.setMatricule(req.getMatricule());
        // grade supprimé
        if (req.getMotDePasse() != null && !req.getMotDePasse().isBlank()) {
            e.setMotDePasse(passwordEncoder.encode(req.getMotDePasse()));
        }
        return toDTO(enseignantRepository.save(e));
    }

    @Transactional
    public void delete(Long id) {
        EnseignantEntity enseignant = enseignantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + id));

        try {
            // Clear all relations first
            clearTeacherRelations(id);
            
            // Flush to ensure all SQL is executed
            entityManager.flush();
            
            // Delete the enseignant
            enseignantRepository.delete(enseignant);
            enseignantRepository.flush();
            
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException(
                "Impossible de supprimer cet enseignant car il est lié à d'autres données. " +
                "Erreur: " + ex.getMessage()
            );
        } catch (Exception ex) {
            throw new RuntimeException("Erreur lors de la suppression de l'enseignant: " + ex.getMessage(), ex);
        }
    }

    private void clearTeacherRelations(Long teacherId) {
        // Ordre important: supprimer d'abord les dépendances, puis mettre à NULL les références
        
        // 1. Supprimer les relations directes (tables de liaison)
        executeNative("DELETE FROM classe_enseignant WHERE enseignant_id = :userId", teacherId);
        executeNative("DELETE FROM enseignant_classe WHERE enseignant_id = :userId", teacherId);
        executeNative("DELETE FROM enseignant_matiere WHERE enseignant_id = :userId", teacherId);
        
        // 2. Supprimer les messages et rendez-vous (liés directement à l'identité)
        executeNative("DELETE FROM rendez_vous WHERE enseignant_id = :userId", teacherId);
        executeNative("DELETE FROM message WHERE expediteur_id = :userId OR destinataire_id = :userId", teacherId);
        
        // 3. Supprimer les annonces
        executeNative("DELETE FROM annonces WHERE auteur_id = :userId", teacherId);
        
        // 4. Mettre à NULL les références dans les données historiques
        executeNative("UPDATE note SET enseignant_id = NULL WHERE enseignant_id = :userId", teacherId);
        executeNative("UPDATE emploi_du_temps SET enseignant_id = NULL WHERE enseignant_id = :userId", teacherId);
        executeNative("UPDATE emploi_de_devoir SET enseignant_id = NULL WHERE enseignant_id = :userId", teacherId);
        
        // 5. Supprimer les tokens de réinitialisation de mot de passe
        executeNative("DELETE FROM password_reset_token WHERE user_id = :userId", teacherId);
        
        // Note: user_role table doesn't exist in this database structure
    }

    private void executeNative(String sql, Long teacherId) {
        try {
            int updated = entityManager.createNativeQuery(sql)
                .setParameter("userId", teacherId)
                .executeUpdate();
            System.out.println("✅ Executed: " + sql.substring(0, Math.min(50, sql.length())) + "... (affected: " + updated + " rows)");
        } catch (RuntimeException e) {
            // Continue when a table/column does not exist in a specific environment.
            System.out.println("⚠️ Ignored error for: " + sql.substring(0, Math.min(50, sql.length())) + "... - " + e.getMessage());
        }
    }

    public EnseignantDTO toggleStatus(Long id, boolean active) {
        EnseignantEntity e = enseignantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + id));
        e.setActive(active);
        return toDTO(enseignantRepository.save(e));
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

    private EnseignantDTO toDTO(EnseignantEntity e) {
        EnseignantDTO dto = new EnseignantDTO();
        dto.setId(e.getId());
        dto.setNom(e.getNom());
        dto.setPrenom(e.getPrenom());
        dto.setEmail(e.getEmail());
        dto.setTelephone(e.getTelephone());
        dto.setSpecialite(e.getSpecialite());
        dto.setMatricule(e.getMatricule());
        // grade supprimé
        dto.setActive(e.isActive());
        return dto;
    }
}
