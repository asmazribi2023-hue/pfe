package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.AbsenceDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class AbsenceService {

    private final AbsenceRepository absenceRepository;
    private final EleveRepository eleveRepository;
    private final ClasseRepository classeRepository;
    private final EmploiDeTempsRepository emploiDeTempsRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public AbsenceService(AbsenceRepository absenceRepository,
                          EleveRepository eleveRepository,
                          ClasseRepository classeRepository,
                          EmploiDeTempsRepository emploiDeTempsRepository,
                          UserRepository userRepository,
                          EmailService emailService) {
        this.absenceRepository = absenceRepository;
        this.eleveRepository = eleveRepository;
        this.classeRepository = classeRepository;
        this.emploiDeTempsRepository = emploiDeTempsRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Transactional
    public List<AbsenceDTO> bulkUpsert(Long classeId, LocalDate date, String seance,
                                        List<Map<String, Object>> absents,
                                        Authentication auth) {
        if (classeId == null) {
            throw new ResponseStatusException(BAD_REQUEST, "La classe est obligatoire");
        }
        if (date == null) {
            throw new ResponseStatusException(BAD_REQUEST, "La date est obligatoire");
        }
        String normalizedSeance = normalizeSeance(seance);
        assertCanWriteAbsences(classeId, auth);
        List<Map<String, Object>> requested = absents == null ? Collections.emptyList() : absents;

        Map<Long, String> requestedAbsences = new LinkedHashMap<>();
        for (Map<String, Object> item : requested) {
            Long eleveId = extractEleveId(item);
            String motif = item == null ? "" : Objects.toString(item.get("motif"), "");
            requestedAbsences.put(eleveId, motif);
        }

        Map<Long, EleveEntity> requestedEleves = new HashMap<>();
        for (Long eleveId : requestedAbsences.keySet()) {
            EleveEntity eleve = eleveRepository.findById(eleveId)
                .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
            if (eleve.getClasse() == null || !classeId.equals(eleve.getClasse().getId())) {
                throw new AccessDeniedException("L'élève " + eleveId + " n'appartient pas à la classe demandée");
            }
            requestedEleves.put(eleveId, eleve);
        }

        List<AbsenceEntity> existing = absenceRepository
            .findByEleve_Classe_IdAndDateAndSeance(classeId, date, normalizedSeance);
        Map<Long, AbsenceEntity> existingByEleveId = existing.stream()
            .filter(a -> a.getEleve() != null && a.getEleve().getId() != null)
            .collect(Collectors.toMap(a -> a.getEleve().getId(), a -> a, (a, b) -> a));

        List<AbsenceEntity> toDelete = existing.stream()
            .filter(a -> a.getEleve() != null && !requestedAbsences.containsKey(a.getEleve().getId()))
            .collect(Collectors.toList());
        if (!toDelete.isEmpty()) {
            absenceRepository.deleteAll(toDelete);
        }

        List<AbsenceDTO> result = new ArrayList<>();
        for (Map.Entry<Long, String> entry : requestedAbsences.entrySet()) {
            Long eleveId = entry.getKey();
            String motif = entry.getValue();
            EleveEntity eleve = requestedEleves.get(eleveId);

            AbsenceEntity absence = existingByEleveId.get(eleveId);
            boolean isNew = absence == null;
            if (absence == null) {
                absence = new AbsenceEntity();
                absence.setEleve(eleve);
                absence.setDate(date);
                absence.setSeance(normalizedSeance);
                absence.setJustifiee(false);
            }
            if (absence.getJustifiee() == null) {
                absence.setJustifiee(false);
            }
            absence.setMotif(motif);
            result.add(toDTO(absenceRepository.save(absence)));

            if (isNew) {
                List<String> parentEmails = eleve.getParents().stream()
                    .map(ParentEntity::getEmail)
                    .filter(email -> email != null && !email.isBlank())
                    .distinct()
                    .collect(Collectors.toList());
                sendEmailToParents(parentEmails, eleve.getNom(), eleve.getPrenom(), date, normalizedSeance);
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<AbsenceDTO> findAll(Long eleveId, Long classeId, LocalDate dateDebut,
                                     LocalDate dateFin, Authentication auth) {
        String role = getRole(auth);
        List<AbsenceEntity> absences;

        if ("ROLE_PARENT".equals(role)) {
            ParentEntity parent = (ParentEntity) userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
            List<EleveEntity> children = eleveRepository.findByParentsContaining(parent);
            List<Long> childIds = children.stream().map(EleveEntity::getId).collect(Collectors.toList());
            absences = absenceRepository.findAll().stream()
                .filter(a -> childIds.contains(a.getEleve().getId()))
                .collect(Collectors.toList());
        } else if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity enseignant = (EnseignantEntity) userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
            Set<Long> classIds = resolveTeacherClassIds(enseignant);
            absences = absenceRepository.findAll().stream()
                .filter(a -> a.getEleve().getClasse() != null &&
                    classIds.contains(a.getEleve().getClasse().getId()))
                .collect(Collectors.toList());
        } else if ("ROLE_ADMIN".equals(role)) {
            absences = absenceRepository.findAll();
        } else {
            throw new AccessDeniedException("Accès non autorisé");
        }

        if (eleveId != null) absences = absences.stream()
            .filter(a -> eleveId.equals(a.getEleve().getId())).collect(Collectors.toList());
        if (classeId != null) absences = absences.stream()
            .filter(a -> a.getEleve().getClasse() != null && classeId.equals(a.getEleve().getClasse().getId()))
            .collect(Collectors.toList());
        if (dateDebut != null) absences = absences.stream()
            .filter(a -> !a.getDate().isBefore(dateDebut)).collect(Collectors.toList());
        if (dateFin != null) absences = absences.stream()
            .filter(a -> !a.getDate().isAfter(dateFin)).collect(Collectors.toList());

        return absences.stream().map(this::toDTO).collect(Collectors.toList());
    }

    // Get existing absences for a class/date/seance (for pre-population)
    @Transactional(readOnly = true)
    public List<AbsenceDTO> findByClasseDateSeance(Long classeId, LocalDate date, String seance, Authentication auth) {
        assertCanReadClasse(classeId, auth);
        String normalizedSeance = normalizeSeance(seance);
        return absenceRepository.findByEleve_Classe_IdAndDateAndSeance(classeId, date, normalizedSeance)
            .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public AbsenceDTO update(Long id, String motif, String seance, Authentication auth) {
        AbsenceEntity a = absenceRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Absence non trouvée: " + id));
        assertCanWriteOnAbsence(a, auth);
        if (motif != null) a.setMotif(motif);
        if (seance != null) a.setSeance(normalizeSeance(seance));
        return toDTO(absenceRepository.save(a));
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        AbsenceEntity a = absenceRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Absence non trouvée: " + id));
        assertCanWriteOnAbsence(a, auth);
        absenceRepository.deleteById(id);
    }

    @Async
    public void sendEmailToParents(List<String> parentEmails, String nom, String prenom, LocalDate date, String seance) {
        for (String email : parentEmails) {
            emailService.sendSimpleEmail(
                email,
                "Absence de " + nom + " " + prenom,
                "Votre enfant " + nom + " " + prenom +
                " a été absent(e) le " + date + " (" + seance + ")."
            );
        }
    }

    private String getRole(Authentication auth) {
        if (auth == null) {
            return "";
        }
        return auth.getAuthorities().stream().map(a -> a.getAuthority()).findFirst().orElse("");
    }

    private void assertCanWriteAbsences(Long classeId, Authentication auth) {
        if (auth == null) {
            throw new AccessDeniedException("Accès refusé");
        }
        String role = getRole(auth);
        if ("ROLE_ADMIN".equals(role)) {
            return;
        }
        if (!"ROLE_ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier les absences");
        }

        UserEntity user = userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        if (!(user instanceof EnseignantEntity enseignant)) {
            throw new AccessDeniedException("Utilisateur enseignant requis");
        }
        ClasseEntity classe = classeRepository.findById(classeId)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId));
        if (!isTeacherAssignedToClasse(enseignant, classe)) {
            throw new AccessDeniedException("Vous n'êtes pas affecté à cette classe");
        }
    }

    private void assertCanWriteOnAbsence(AbsenceEntity absence, Authentication auth) {
        if (absence.getEleve() == null || absence.getEleve().getClasse() == null) {
            throw new AccessDeniedException("Absence invalide: classe introuvable");
        }
        assertCanWriteAbsences(absence.getEleve().getClasse().getId(), auth);
    }

    private void assertCanReadClasse(Long classeId, Authentication auth) {
        if (auth == null) {
            throw new AccessDeniedException("Accès refusé");
        }
        String role = getRole(auth);
        if ("ROLE_ADMIN".equals(role)) {
            return;
        }

        UserEntity user = userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        if ("ROLE_ENSEIGNANT".equals(role) && user instanceof EnseignantEntity enseignant) {
            ClasseEntity classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId));
            if (isTeacherAssignedToClasse(enseignant, classe)) {
                return;
            }
        }

        if ("ROLE_PARENT".equals(role) && user instanceof ParentEntity parent) {
            boolean hasChildInClass = eleveRepository.findByParentsContaining(parent).stream()
                .anyMatch(e -> e.getClasse() != null && classeId.equals(e.getClasse().getId()));
            if (hasChildInClass) {
                return;
            }
        }

        throw new AccessDeniedException("Accès non autorisé à cette classe");
    }

    private Set<Long> resolveTeacherClassIds(EnseignantEntity enseignant) {
        Set<Long> classIds = classeRepository.findAll().stream()
            .filter(c -> c.hasEnseignant(enseignant.getId()))
            .map(ClasseEntity::getId)
            .collect(Collectors.toCollection(HashSet::new));

        classIds.addAll(emploiDeTempsRepository.findByEnseignantId(enseignant.getId()).stream()
            .map(slot -> slot.getClasse() != null ? slot.getClasse().getId() : null)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet()));
        return classIds;
    }

    private boolean isTeacherAssignedToClasse(EnseignantEntity enseignant, ClasseEntity classe) {
        if (classe == null || classe.getId() == null) {
            return false;
        }
        return resolveTeacherClassIds(enseignant).contains(classe.getId());
    }

    private String normalizeSeance(String seance) {
        if (seance == null) {
            throw new ResponseStatusException(BAD_REQUEST, "La séance est obligatoire");
        }
        String normalized = seance.trim().toUpperCase(Locale.ROOT);
        if (!"MATIN".equals(normalized) && !"APRES_MIDI".equals(normalized)) {
            throw new ResponseStatusException(BAD_REQUEST, "Séance invalide (MATIN/APRES_MIDI)");
        }
        return normalized;
    }

    private Long extractEleveId(Map<String, Object> item) {
        if (item == null || item.get("eleveId") == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Chaque absence doit contenir eleveId");
        }
        try {
            return Long.valueOf(item.get("eleveId").toString());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "eleveId invalide");
        }
    }

    private AbsenceDTO toDTO(AbsenceEntity a) {
        AbsenceDTO dto = new AbsenceDTO();
        dto.setId(a.getId());
        dto.setDate(a.getDate());
        dto.setSeance(a.getSeance());
        dto.setMotif(a.getMotif());
        if (a.getEleve() != null) {
            AbsenceDTO.EleveInfo ei = new AbsenceDTO.EleveInfo();
            ei.setId(a.getEleve().getId());
            ei.setNom(a.getEleve().getNom());
            ei.setPrenom(a.getEleve().getPrenom());
            dto.setEleve(ei);
            if (a.getEleve().getClasse() != null) {
                AbsenceDTO.ClasseInfo ci = new AbsenceDTO.ClasseInfo();
                ci.setId(a.getEleve().getClasse().getId());
                ci.setNom(a.getEleve().getClasse().getNom());
                dto.setClasse(ci);
            }
        }
        return dto;
    }
}
