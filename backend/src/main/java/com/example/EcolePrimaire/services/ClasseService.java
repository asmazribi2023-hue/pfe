package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.ClasseDTO;
import com.example.EcolePrimaire.DTO.ClasseDetailDTO;
import com.example.EcolePrimaire.DTO.EleveDTO;
import com.example.EcolePrimaire.entities.ClasseEntity;
import com.example.EcolePrimaire.entities.EleveEntity;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.AnnonceRepository;
import com.example.EcolePrimaire.repository.ClasseRepository;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.DevoirRepository;
import com.example.EcolePrimaire.repository.EmploiDeTempsRepository;
import com.example.EcolePrimaire.repository.EnseignantRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ClasseService {

    private final ClasseRepository classeRepository;
    private final EleveRepository eleveRepository;
    private final EnseignantRepository enseignantRepository;
    private final UserRepository userRepository;
    private final EmploiDeTempsRepository emploiDeTempsRepository;
    private final DevoirRepository emploiDeDevoirRepository;
    private final AnnonceRepository annonceRepository;

    public ClasseService(ClasseRepository classeRepository,
                         EleveRepository eleveRepository,
                         EnseignantRepository enseignantRepository,
                         UserRepository userRepository,
                         EmploiDeTempsRepository emploiDeTempsRepository,
                         DevoirRepository emploiDeDevoirRepository,
                         AnnonceRepository annonceRepository) {
        this.classeRepository = classeRepository;
        this.eleveRepository = eleveRepository;
        this.enseignantRepository = enseignantRepository;
        this.userRepository = userRepository;
        this.emploiDeTempsRepository = emploiDeTempsRepository;
        this.emploiDeDevoirRepository = emploiDeDevoirRepository;
        this.annonceRepository = annonceRepository;
    }

    @Transactional(readOnly = true)
    public List<ClasseDTO> findAll(Authentication auth) {
        UserEntity currentUser = getCurrentUser(auth);
        return scopeClassesForUser(currentUser, classeRepository.findAll()).stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ClasseDetailDTO findById(Long id, Authentication auth) {
        ClasseEntity c = classeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + id));
        UserEntity currentUser = getCurrentUser(auth);
        if (!canAccessClasse(currentUser, c)) {
            throw new AccessDeniedException("Accès non autorisé");
        }
        return toDetailDTO(c);
    }

    @Transactional
    public ClasseDTO create(Map<String, Object> req) {
        ClasseEntity c = new ClasseEntity();
        fillFromMap(c, req);
        return toDTO(classeRepository.save(c));
    }

    @Transactional
    public ClasseDTO update(Long id, Map<String, Object> req) {
        ClasseEntity c = classeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + id));
        fillFromMap(c, req);
        return toDTO(classeRepository.save(c));
    }

    @Transactional
    public void delete(Long id) {
        ClasseEntity c = classeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + id));
        List<EleveEntity> eleves = eleveRepository.findByClasse_Id(id);
        if (!eleves.isEmpty()) {
            throw new ConflictException("Impossible de supprimer une classe contenant des élèves");
        }
        if (!emploiDeTempsRepository.findByClasseId(id).isEmpty()) {
            throw new ConflictException("Impossible de supprimer une classe ayant des créneaux d'emploi du temps");
        }
        if (!emploiDeDevoirRepository.findByClasse_Id(id).isEmpty()) {
            throw new ConflictException("Impossible de supprimer une classe ayant des devoirs");
        }
        if (annonceRepository.existsByClasse_Id(id)) {
            throw new ConflictException("Impossible de supprimer une classe liée à des annonces");
        }
        classeRepository.deleteById(id);
    }

    @Transactional
    public ClasseDTO assignTeacher(Long id, Long enseignantId) {
        ClasseEntity c = classeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + id));
        if (enseignantId == null) {
            // Retirer tous les enseignants (cas "retirer")
            c.getEnseignants().clear();
        } else {
            EnseignantEntity e = enseignantRepository.findById(enseignantId)
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + enseignantId));
            // Ajouter sans écraser les autres enseignants
            if (!c.getEnseignants().contains(e)) {
                c.getEnseignants().add(e);
            }
        }
        return toDTO(classeRepository.save(c));
    }

    @Transactional
    public ClasseDTO removeTeacher(Long classeId, Long enseignantId) {
        ClasseEntity c = classeRepository.findById(classeId)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId));
        c.getEnseignants().removeIf(e -> e.getId().equals(enseignantId));
        return toDTO(classeRepository.save(c));
    }

    @Transactional
    public ClasseDetailDTO bulkAddStudents(Long id, List<Long> eleveIds) {
        ClasseEntity c = classeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + id));
        for (Long eleveId : eleveIds) {
            EleveEntity e = eleveRepository.findById(eleveId)
                .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
            e.setClasse(c);
            eleveRepository.save(e);
        }
        return toDetailDTO(classeRepository.findById(id).get());
    }

    @Transactional
    public void removeStudent(Long classeId, Long eleveId) {
        EleveEntity e = eleveRepository.findById(eleveId)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
        if (e.getClasse() == null || !e.getClasse().getId().equals(classeId)) {
            throw new ResourceNotFoundException("Élève non trouvé dans cette classe");
        }
        e.setClasse(null);
        eleveRepository.save(e);
    }

    // Legacy method used by old code
    public ClasseEntity getClasseById(Long id) {
        return classeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + id));
    }

    private void fillFromMap(ClasseEntity c, Map<String, Object> req) {
        if (req.containsKey("nom")) c.setNom((String) req.get("nom"));
        if (req.containsKey("anneeScalaire")) c.setAnneeScalaire((String) req.get("anneeScalaire"));
        // enseignantPrincipalId conservé pour compatibilité — ajoute l'enseignant à la liste
        if (req.containsKey("enseignantPrincipalId") && req.get("enseignantPrincipalId") != null) {
            Long eid = Long.valueOf(req.get("enseignantPrincipalId").toString());
            EnseignantEntity e = enseignantRepository.findById(eid)
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + eid));
            if (!c.getEnseignants().contains(e)) {
                c.getEnseignants().add(e);
            }
        }
    }

    private UserEntity getCurrentUser(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new AccessDeniedException("Accès refusé");
        }
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private List<ClasseEntity> scopeClassesForUser(UserEntity user, List<ClasseEntity> classes) {
        String role = normalizeRole(user.getRole());
        if ("ADMIN".equals(role)) {
            return classes;
        }
        if ("ENSEIGNANT".equals(role)) {
            if (!(user instanceof EnseignantEntity enseignant)) {
                throw new AccessDeniedException("Utilisateur enseignant requis");
            }
            Set<Long> allowedClassIds = resolveTeacherClassIds(enseignant);
            return classes.stream()
                .filter(c -> c.getId() != null && allowedClassIds.contains(c.getId()))
                .collect(Collectors.toList());
        }
        if ("PARENT".equals(role)) {
            if (!(user instanceof ParentEntity parent)) {
                throw new AccessDeniedException("Utilisateur parent requis");
            }
            Set<Long> childClassIds = eleveRepository.findByParentsContaining(parent).stream()
                .filter(e -> e.getClasse() != null)
                .map(e -> e.getClasse().getId())
                .collect(Collectors.toSet());
            return classes.stream()
                .filter(c -> childClassIds.contains(c.getId()))
                .collect(Collectors.toList());
        }
        throw new AccessDeniedException("Rôle non autorisé");
    }

    private boolean canAccessClasse(UserEntity user, ClasseEntity classe) {
        return scopeClassesForUser(user, List.of(classe)).size() == 1;
    }

    private Set<Long> resolveTeacherClassIds(EnseignantEntity enseignant) {
        // Classes où l'enseignant est dans la liste ManyToMany
        Set<Long> classIds = classeRepository.findAll().stream()
            .filter(c -> c.getEnseignants() != null &&
                c.getEnseignants().stream().anyMatch(e -> enseignant.getId().equals(e.getId())))
            .map(ClasseEntity::getId)
            .collect(Collectors.toCollection(HashSet::new));

        // Classes via emploi du temps
        classIds.addAll(emploiDeTempsRepository.findByEnseignantId(enseignant.getId()).stream()
            .map(slot -> slot.getClasse() != null ? slot.getClasse().getId() : null)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet()));
        return classIds;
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

    private ClasseDTO toDTO(ClasseEntity c) {
        ClasseDTO dto = new ClasseDTO();
        dto.setId(c.getId());
        dto.setNom(c.getNom());
        dto.setAnneeScalaire(c.getAnneeScalaire());
        if (c.getEnseignants() != null) {
            dto.setEnseignants(c.getEnseignants().stream().map(e -> {
                ClasseDTO.EnseignantInfo ei = new ClasseDTO.EnseignantInfo();
                ei.setId(e.getId());
                ei.setNom(e.getNom());
                ei.setPrenom(e.getPrenom());
                return ei;
            }).collect(Collectors.toList()));
        } else {
            dto.setEnseignants(new java.util.ArrayList<>());
        }
        List<EleveEntity> eleves = eleveRepository.findByClasse_Id(c.getId());
        dto.setEleveCount(eleves.size());
        return dto;
    }

    private ClasseDetailDTO toDetailDTO(ClasseEntity c) {
        ClasseDetailDTO dto = new ClasseDetailDTO();
        dto.setId(c.getId());
        dto.setNom(c.getNom());
        dto.setAnneeScalaire(c.getAnneeScalaire());
        if (c.getEnseignants() != null) {
            dto.setEnseignants(c.getEnseignants().stream().map(e -> {
                ClasseDTO.EnseignantInfo ei = new ClasseDTO.EnseignantInfo();
                ei.setId(e.getId());
                ei.setNom(e.getNom());
                ei.setPrenom(e.getPrenom());
                return ei;
            }).collect(Collectors.toList()));
        } else {
            dto.setEnseignants(new java.util.ArrayList<>());
        }
        List<EleveEntity> eleves = eleveRepository.findByClasse_Id(c.getId());
        dto.setEleveCount(eleves.size());
        dto.setEleves(eleves.stream().map(e -> {
            EleveDTO ed = new EleveDTO();
            ed.setId(e.getId());
            ed.setNom(e.getNom());
            ed.setPrenom(e.getPrenom());
            return ed;
        }).collect(Collectors.toList()));
        return dto;
    }
}
