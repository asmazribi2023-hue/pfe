package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.RendezVousDTO;
import com.example.EcolePrimaire.DTO.RendezVousRequest;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.entities.RendezVousEntity;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.EnseignantRepository;
import com.example.EcolePrimaire.repository.RendezVousRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class RendezVousService {

    private final RendezVousRepository repository;
    private final UserRepository userRepository;
    private final EnseignantRepository enseignantRepository;
    private final EleveRepository eleveRepository;
    private final EmailService emailService;

    public RendezVousService(RendezVousRepository repository,
                             UserRepository userRepository,
                             EnseignantRepository enseignantRepository,
                             EleveRepository eleveRepository,
                             EmailService emailService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.enseignantRepository = enseignantRepository;
        this.eleveRepository = eleveRepository;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public List<RendezVousDTO> findAll(Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        List<RendezVousEntity> all;
        if ("ADMIN".equals(role)) {
            all = repository.findAllByOrderByDateDescHeureDesc();
        } else if ("PARENT".equals(role)) {
            all = repository.findByParentIdOrderByDateDescHeureDesc(me.getId());
        } else if ("ENSEIGNANT".equals(role)) {
            all = repository.findByEnseignantIdOrderByDateDescHeureDesc(me.getId());
        } else {
            throw new AccessDeniedException("Accès refusé");
        }
        return all.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public RendezVousDTO create(RendezVousRequest req, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        if (!"PARENT".equals(role)) {
            throw new AccessDeniedException("Seuls les parents peuvent demander un rendez-vous");
        }
        if (!(me instanceof ParentEntity parent)) {
            throw new AccessDeniedException("Utilisateur parent requis");
        }

        EnseignantEntity enseignant = enseignantRepository.findById(req.getEnseignantId())
            .orElseThrow(() -> new ResourceNotFoundException("Enseignant introuvable: " + req.getEnseignantId()));
        ensureParentTeacherLink(parent, enseignant);
        String heure = normalizeHeure(req.getHeure());
        validateDateTime(req.getDate(), heure);

        Set<String> blockingStatuses = Set.of("EN_ATTENTE", "CONFIRME");
        if (repository.existsByEnseignantIdAndDateAndHeureAndStatutIn(
            enseignant.getId(), req.getDate(), heure, blockingStatuses)) {
            throw new ConflictException("Cet enseignant a déjà un rendez-vous sur ce créneau");
        }
        if (repository.existsByParentIdAndDateAndHeureAndStatutIn(
            parent.getId(), req.getDate(), heure, blockingStatuses)) {
            throw new ConflictException("Vous avez déjà un rendez-vous sur ce créneau");
        }

        RendezVousEntity rv = new RendezVousEntity();
        rv.setDate(req.getDate());
        rv.setHeure(heure);
        rv.setStatut("EN_ATTENTE");
        rv.setParent(parent);
        rv.setEnseignant(enseignant);

        RendezVousEntity saved = repository.save(rv);

        if (enseignant.getEmail() != null) {
            emailService.sendSimpleEmail(
                enseignant.getEmail(),
                "Nouvelle demande de rendez-vous",
                "Un parent a demandé un rendez-vous le " + req.getDate() + " à " + req.getHeure()
            );
        }
        return toDTO(saved);
    }

    @Transactional
    public RendezVousDTO updateStatus(Long id, String statut, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        if (!"ADMIN".equals(role) && !"ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Seuls les enseignants ou admins peuvent changer le statut");
        }

        String normalizedStatus = normalizeStatus(statut);
        RendezVousEntity rv = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Rendez-vous introuvable: " + id));

        if ("ENSEIGNANT".equals(role)) {
            if (rv.getEnseignant() == null || !rv.getEnseignant().getId().equals(me.getId())) {
                throw new AccessDeniedException("Vous ne pouvez pas modifier ce rendez-vous");
            }
        }

        if ("CONFIRME".equals(normalizedStatus)
            && rv.getEnseignant() != null
            && repository.existsByEnseignantIdAndDateAndHeureAndStatutAndIdNot(
                rv.getEnseignant().getId(), rv.getDate(), rv.getHeure(), "CONFIRME", rv.getId())) {
            throw new ConflictException("Un autre rendez-vous est déjà confirmé sur ce créneau");
        }

        rv.setStatut(normalizedStatus);
        return toDTO(repository.save(rv));
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        RendezVousEntity rv = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Rendez-vous introuvable: " + id));

        if ("ADMIN".equals(role)) {
            // Admin peut tout supprimer
            repository.delete(rv);
            return;
        }
        if ("ENSEIGNANT".equals(role)) {
            // Enseignant peut supprimer ses propres RDV
            if (rv.getEnseignant() == null || !rv.getEnseignant().getId().equals(me.getId())) {
                throw new AccessDeniedException("Vous ne pouvez pas supprimer ce rendez-vous");
            }
            repository.delete(rv);
            return;
        }
        if ("PARENT".equals(role)) {
            if (rv.getParent() == null || !rv.getParent().getId().equals(me.getId())) {
                throw new AccessDeniedException("Ce rendez-vous ne vous appartient pas");
            }
            // Parent peut supprimer seulement EN_ATTENTE ou REFUSE
            if ("CONFIRME".equals(rv.getStatut())) {
                throw new ConflictException("Impossible de supprimer un rendez-vous confirmé. Contactez l'enseignant.");
            }
            repository.delete(rv);
            return;
        }
        throw new AccessDeniedException("Accès refusé");
    }

    @Transactional
    public RendezVousDTO reschedule(Long id, String newDate, String newHeure, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());

        RendezVousEntity rv = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Rendez-vous introuvable: " + id));

        // Vérifier les droits
        if ("PARENT".equals(role)) {
            if (rv.getParent() == null || !rv.getParent().getId().equals(me.getId())) {
                throw new AccessDeniedException("Ce rendez-vous ne vous appartient pas");
            }
            // Parent peut modifier seulement si REFUSE
            if (!"REFUSE".equals(rv.getStatut())) {
                throw new ConflictException("Vous ne pouvez modifier que les rendez-vous refusés");
            }
        } else if ("ENSEIGNANT".equals(role)) {
            if (rv.getEnseignant() == null || !rv.getEnseignant().getId().equals(me.getId())) {
                throw new AccessDeniedException("Vous ne pouvez pas modifier ce rendez-vous");
            }
        } else if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException("Accès refusé");
        }

        // Valider et appliquer la nouvelle date/heure
        String heure = normalizeHeure(newHeure);
        LocalDate date;
        try {
            date = LocalDate.parse(newDate);
        } catch (Exception e) {
            throw new ResponseStatusException(BAD_REQUEST, "Format de date invalide (YYYY-MM-DD)");
        }
        validateDateTime(date, heure);

        rv.setDate(date);
        rv.setHeure(heure);
        rv.setStatut("EN_ATTENTE"); // Remet en attente après modification
        return toDTO(repository.save(rv));
    }

    private UserEntity getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private String normalizeStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!"EN_ATTENTE".equals(normalized) && !"CONFIRME".equals(normalized) && !"REFUSE".equals(normalized)) {
            throw new ResponseStatusException(BAD_REQUEST, "Statut invalide");
        }
        return normalized;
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

    private String normalizeHeure(String heure) {
        if (heure == null || heure.isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "L'heure est obligatoire");
        }
        try {
            return LocalTime.parse(heure.trim()).toString();
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Format d'heure invalide (HH:mm)");
        }
    }

    private void validateDateTime(LocalDate date, String heure) {
        if (date == null) {
            throw new ResponseStatusException(BAD_REQUEST, "La date est obligatoire");
        }
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new ResponseStatusException(BAD_REQUEST, "La date du rendez-vous doit être dans le futur");
        }
        if (date.equals(today)) {
            LocalTime slotTime = LocalTime.parse(heure);
            if (!slotTime.isAfter(LocalTime.now())) {
                throw new ResponseStatusException(BAD_REQUEST, "L'heure du rendez-vous doit être dans le futur");
            }
        }
    }

    private void ensureParentTeacherLink(ParentEntity parent, EnseignantEntity enseignant) {
        boolean linked = eleveRepository.findByParentsContaining(parent).stream()
            .anyMatch(e -> e.getClasse() != null
                && e.getClasse().hasEnseignant(enseignant.getId()));
        if (!linked) {
            throw new AccessDeniedException("Vous ne pouvez demander un rendez-vous qu'avec les enseignants de vos enfants");
        }
    }

    private RendezVousDTO toDTO(RendezVousEntity rv) {
        RendezVousDTO dto = new RendezVousDTO();
        dto.setId(rv.getId());
        dto.setDate(rv.getDate());
        dto.setHeure(rv.getHeure());
        dto.setStatut(rv.getStatut());
        if (rv.getParent() != null) {
            RendezVousDTO.ParentInfo parentInfo = new RendezVousDTO.ParentInfo();
            parentInfo.setId(rv.getParent().getId());
            parentInfo.setNom(rv.getParent().getNom());
            parentInfo.setPrenom(rv.getParent().getPrenom());
            dto.setParent(parentInfo);
        }
        if (rv.getEnseignant() != null) {
            RendezVousDTO.EnseignantInfo ensInfo = new RendezVousDTO.EnseignantInfo();
            ensInfo.setId(rv.getEnseignant().getId());
            ensInfo.setNom(rv.getEnseignant().getNom());
            ensInfo.setPrenom(rv.getEnseignant().getPrenom());
            dto.setEnseignant(ensInfo);
        }
        return dto;
    }
}
