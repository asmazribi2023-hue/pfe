package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.SlotDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class EmploiDeTempsService {

    private final EmploiDeTempsRepository emploiRepository;
    private final ClasseRepository classeRepository;
    private final MatiereRepository matiereRepository;
    private final EnseignantRepository enseignantRepository;
    private final UserRepository userRepository;
    private final EleveRepository eleveRepository;

    public EmploiDeTempsService(EmploiDeTempsRepository emploiRepository,
                                 ClasseRepository classeRepository,
                                 MatiereRepository matiereRepository,
                                 EnseignantRepository enseignantRepository,
                                 UserRepository userRepository,
                                 EleveRepository eleveRepository) {
        this.emploiRepository = emploiRepository;
        this.classeRepository = classeRepository;
        this.matiereRepository = matiereRepository;
        this.enseignantRepository = enseignantRepository;
        this.userRepository = userRepository;
        this.eleveRepository = eleveRepository;
    }

    @Transactional(readOnly = true)
    public List<SlotDTO> findByClasse(Long classeId, Authentication auth) {
        List<EmploiDeTempsEntity> slots = emploiRepository.findByClasseId(classeId);
        if (auth == null) {
            return slots.stream().map(this::toDTO).collect(Collectors.toList());
        }

        String role = getRole(auth);
        if ("ROLE_PARENT".equals(role)) {
            UserEntity user = getCurrentUser(auth);
            if (!(user instanceof ParentEntity parent)) {
                throw new AccessDeniedException("Utilisateur parent requis");
            }
            boolean allowed = eleveRepository.findByParentsContaining(parent).stream()
                .anyMatch(e -> e.getClasse() != null && classeId.equals(e.getClasse().getId()));
            if (!allowed) {
                throw new AccessDeniedException("Accès non autorisé à cette classe");
            }
        } else if ("ROLE_ENSEIGNANT".equals(role)) {
            UserEntity user = getCurrentUser(auth);
            if (!(user instanceof EnseignantEntity enseignant)) {
                throw new AccessDeniedException("Utilisateur enseignant requis");
            }
            ClasseEntity classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId));
            boolean isPrincipal = classe.hasEnseignant(enseignant.getId());
            boolean teachesInClass = slots.stream()
                .anyMatch(slot -> slot.getEnseignant() != null
                    && enseignant.getId().equals(slot.getEnseignant().getId()));
            if (!isPrincipal && !teachesInClass) {
                throw new AccessDeniedException("Vous n'êtes pas autorisé à consulter cette classe");
            }
        } else if (!"ROLE_ADMIN".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }

        return slots.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<SlotDTO> findByEnseignant(Long enseignantId, Authentication auth) {
        if (auth == null) {
            throw new AccessDeniedException("Accès refusé");
        }
        String role = getRole(auth);
        if ("ROLE_PARENT".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }
        if ("ROLE_ENSEIGNANT".equals(role)) {
            UserEntity user = getCurrentUser(auth);
            if (!(user instanceof EnseignantEntity enseignant) || !enseignant.getId().equals(enseignantId)) {
                throw new AccessDeniedException("Vous ne pouvez consulter que votre propre emploi du temps");
            }
        } else if (!"ROLE_ADMIN".equals(role)) {
            throw new AccessDeniedException("Accès non autorisé");
        }
        return emploiRepository.findByEnseignantId(enseignantId).stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional
    public SlotDTO create(Map<String, Object> req) {
        EmploiDeTempsEntity slot = buildFromMap(new EmploiDeTempsEntity(), req);
        checkOverlap(slot, null);
        return toDTO(emploiRepository.save(slot));
    }

    @Transactional
    public SlotDTO update(Long id, Map<String, Object> req) {
        EmploiDeTempsEntity slot = emploiRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Créneau non trouvé: " + id));
        buildFromMap(slot, req);
        checkOverlap(slot, id);
        return toDTO(emploiRepository.save(slot));
    }

    @Transactional
    public void delete(Long id) {
        if (!emploiRepository.existsById(id)) throw new ResourceNotFoundException("Créneau non trouvé: " + id);
        emploiRepository.deleteById(id);
    }

    private void checkOverlap(EmploiDeTempsEntity slot, Long excludeId) {
        if (slot.getClasse() == null || slot.getJour() == null) return;
        validateTimeRange(slot.getHeureDebut(), slot.getHeureFin());
        List<EmploiDeTempsEntity> existing = emploiRepository.findByClasseId(slot.getClasse().getId());
        for (EmploiDeTempsEntity e : existing) {
            if (excludeId != null && e.getId().equals(excludeId)) continue;
            if (!e.getJour().equals(slot.getJour())) continue;
            // Simple overlap check: times overlap if start < other.end AND end > other.start
            if (slot.getHeureDebut().compareTo(e.getHeureFin()) < 0 &&
                slot.getHeureFin().compareTo(e.getHeureDebut()) > 0) {
                throw new ConflictException("Conflit d'horaire détecté");
            }
        }
    }

    private EmploiDeTempsEntity buildFromMap(EmploiDeTempsEntity e, Map<String, Object> req) {
        if (req.containsKey("jour")) e.setJour((String) req.get("jour"));
        if (req.containsKey("heureDebut")) e.setHeureDebut((String) req.get("heureDebut"));
        if (req.containsKey("heureFin")) e.setHeureFin((String) req.get("heureFin"));
        if (req.containsKey("salle")) e.setSalle((String) req.get("salle"));
        if (req.containsKey("classeId") && req.get("classeId") != null) {
            Long cid = Long.valueOf(req.get("classeId").toString());
            e.setClasse(classeRepository.findById(cid)
                .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + cid)));
        }
        if (req.containsKey("matiereId") && req.get("matiereId") != null) {
            Long mid = Long.valueOf(req.get("matiereId").toString());
            e.setMatiere(matiereRepository.findById(mid)
                .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée: " + mid)));
        }
        if (req.containsKey("enseignantId") && req.get("enseignantId") != null) {
            Long eid = Long.valueOf(req.get("enseignantId").toString());
            e.setEnseignant(enseignantRepository.findById(eid)
                .orElseThrow(() -> new ResourceNotFoundException("Enseignant non trouvé: " + eid)));
        }
        return e;
    }

    private String getRole(Authentication auth) {
        if (auth == null) {
            return "";
        }
        return auth.getAuthorities().stream().map(a -> a.getAuthority()).findFirst().orElse("");
    }

    private UserEntity getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private void validateTimeRange(String heureDebut, String heureFin) {
        if (heureDebut == null || heureFin == null || heureDebut.isBlank() || heureFin.isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "Les heures de début et de fin sont obligatoires");
        }
        try {
            LocalTime start = LocalTime.parse(heureDebut);
            LocalTime end = LocalTime.parse(heureFin);
            if (!start.isBefore(end)) {
                throw new ResponseStatusException(BAD_REQUEST, "L'heure de début doit être avant l'heure de fin");
            }
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Format d'heure invalide (HH:mm)");
        }
    }

    private SlotDTO toDTO(EmploiDeTempsEntity e) {
        SlotDTO dto = new SlotDTO();
        dto.setId(e.getId());
        dto.setJour(e.getJour());
        dto.setHeureDebut(e.getHeureDebut());
        dto.setHeureFin(e.getHeureFin());
        dto.setSalle(e.getSalle());
        if (e.getClasse() != null) {
            SlotDTO.ClasseInfo ci = new SlotDTO.ClasseInfo();
            ci.setId(e.getClasse().getId()); ci.setNom(e.getClasse().getNom());
            dto.setClasse(ci);
        }
        if (e.getMatiere() != null) {
            SlotDTO.MatiereInfo mi = new SlotDTO.MatiereInfo();
            mi.setId(e.getMatiere().getId()); mi.setNom(e.getMatiere().getNom());
            dto.setMatiere(mi);
        }
        if (e.getEnseignant() != null) {
            SlotDTO.EnseignantInfo ei = new SlotDTO.EnseignantInfo();
            ei.setId(e.getEnseignant().getId());
            ei.setNom(e.getEnseignant().getNom());
            ei.setPrenom(e.getEnseignant().getPrenom());
            dto.setEnseignant(ei);
        }
        return dto;
    }
}
