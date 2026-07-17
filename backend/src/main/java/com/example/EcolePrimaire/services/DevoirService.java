package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.DevoirDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DevoirService {

    private final DevoirRepository devoirRepository;
    private final ClasseRepository classeRepository;
    private final MatiereRepository matiereRepository;
    private final UserRepository userRepository;
    private final EleveRepository eleveRepository;
    private final ParentRepository parentRepository;
    private final EmailService emailService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public DevoirService(DevoirRepository devoirRepository,
                         ClasseRepository classeRepository,
                         MatiereRepository matiereRepository,
                         UserRepository userRepository,
                         EleveRepository eleveRepository,
                         ParentRepository parentRepository,
                         EmailService emailService) {
        this.devoirRepository = devoirRepository;
        this.classeRepository = classeRepository;
        this.matiereRepository = matiereRepository;
        this.userRepository = userRepository;
        this.eleveRepository = eleveRepository;
        this.parentRepository = parentRepository;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public DevoirDTO findById(Long id) {
        DevoirEntity devoir = devoirRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Devoir non trouvé: " + id));
        return toDTO(devoir);
    }

    @Transactional(readOnly = true)
    public List<DevoirDTO> findAll(Long classeId, Long matiereId, Authentication auth) {
        String role = getRole(auth);
        System.out.println("🔍 [DevoirService] findAll called");
        System.out.println("   Role: " + role);
        System.out.println("   Email: " + (auth != null ? auth.getName() : "NULL"));
        System.out.println("   classeId param: " + classeId);
        System.out.println("   matiereId param: " + matiereId);
        
        List<DevoirEntity> devoirs;

        if ("ROLE_PARENT".equals(role)) {
            System.out.println("   → PARENT detected, checking children...");
            // Chercher le parent via UserRepository (plus fiable)
            UserEntity user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
            if (!(user instanceof ParentEntity parent)) {
                System.out.println("   ❌ User is not a ParentEntity!");
                throw new AccessDeniedException("Utilisateur parent requis");
            }
            System.out.println("   ✅ ParentEntity found: " + parent.getId());
            
            List<EleveEntity> children = eleveRepository.findByParentsContaining(parent);
            System.out.println("   Children found: " + children.size());
            
            List<Long> classIds = children.stream()
                .filter(e -> e.getClasse() != null)
                .map(e -> e.getClasse().getId()).distinct().collect(Collectors.toList());
            System.out.println("   Class IDs: " + classIds);
            
            if (classIds.isEmpty()) {
                System.out.println("   ⚠️  No classes found for parent's children, returning empty list");
                return List.of();
            }
            
            devoirs = devoirRepository.findAll().stream()
                .filter(d -> d.getClasse() != null && classIds.contains(d.getClasse().getId()))
                .collect(Collectors.toList());
            System.out.println("   Devoirs found: " + devoirs.size());
        } else if ("ROLE_ENSEIGNANT".equals(role)) {
            System.out.println("   → ENSEIGNANT detected");
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            // Avec ManyToMany : classes où l'enseignant est dans la liste
            List<Long> classIds = classeRepository.findAll().stream()
                .filter(c -> c.hasEnseignant(enseignant.getId()))
                .map(ClasseEntity::getId)
                .collect(Collectors.toList());
            devoirs = devoirRepository.findAll().stream()
                .filter(d -> d.getClasse() != null && classIds.contains(d.getClasse().getId()))
                .collect(Collectors.toList());
        } else if ("ROLE_ADMIN".equals(role)) {
            System.out.println("   → ADMIN detected, returning all devoirs");
            devoirs = devoirRepository.findAll();
        } else {
            System.out.println("   ❌ Unknown role: " + role);
            throw new AccessDeniedException("Accès non autorisé");
        }

        if (classeId != null) devoirs = devoirs.stream()
            .filter(d -> d.getClasse() != null && classeId.equals(d.getClasse().getId()))
            .collect(Collectors.toList());
        if (matiereId != null) devoirs = devoirs.stream()
            .filter(d -> d.getMatiere() != null && matiereId.equals(d.getMatiere().getId()))
            .collect(Collectors.toList());

        System.out.println("   Final devoirs count: " + devoirs.size());
        return devoirs.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public DevoirDTO create(String titre, String description, String dateRemise,
                             Long classeId, Long matiereId, MultipartFile file, Authentication auth) throws IOException {
        validateWriteRole(auth);

        DevoirEntity devoir = new DevoirEntity();
        devoir.setTitre(titre);
        devoir.setDescription(description);
        if (dateRemise != null && !dateRemise.isBlank()) devoir.setDateRemise(LocalDate.parse(dateRemise));
        if (classeId != null) devoir.setClasse(classeRepository.findById(classeId)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId)));
        if (matiereId != null) devoir.setMatiere(matiereRepository.findById(matiereId)
            .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée: " + matiereId)));

        String role = getRole(auth);
        if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            assertTeacherCanPublishInClasse(enseignant, devoir.getClasse());
            devoir.setEnseignant(enseignant);
        }

        if (file != null && !file.isEmpty()) {
            devoir.setFichierUrl(saveFile(file));
            devoir.setFichierNomOriginal(getOriginalFilename(file));
        }

        DevoirEntity saved = devoirRepository.save(devoir);
        if (saved.getClasse() != null) {
            notifyParents(saved.getClasse().getId(), saved.getTitre());
        }
        DevoirDTO dto = toDTO(saved);
        return dto;
    }

    @Transactional
    public DevoirDTO update(Long id, String titre, String description, String dateRemise,
                             Long classeId, Long matiereId, MultipartFile file, Authentication auth) throws IOException {
        DevoirEntity devoir = devoirRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Devoir non trouvé: " + id));
        checkOwnership(devoir, auth);

        if (titre != null) devoir.setTitre(titre);
        if (description != null) devoir.setDescription(description);
        if (dateRemise != null && !dateRemise.isBlank()) devoir.setDateRemise(LocalDate.parse(dateRemise));
        if (classeId != null) devoir.setClasse(classeRepository.findById(classeId)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée")));
        if (matiereId != null) devoir.setMatiere(matiereRepository.findById(matiereId)
            .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée")));

        if ("ROLE_ENSEIGNANT".equals(getRole(auth))) {
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            assertTeacherCanPublishInClasse(enseignant, devoir.getClasse());
        }

        if (file != null && !file.isEmpty()) {
            deleteFile(devoir.getFichierUrl());
            devoir.setFichierUrl(saveFile(file));
            devoir.setFichierNomOriginal(getOriginalFilename(file));
        }
        return toDTO(devoirRepository.save(devoir));
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        DevoirEntity devoir = devoirRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Devoir non trouvé: " + id));
        checkOwnership(devoir, auth);
        deleteFile(devoir.getFichierUrl());
        devoirRepository.delete(devoir);
    }

    private String saveFile(MultipartFile file) throws IOException {
        Path dir = Paths.get(uploadDir);
        if (!Files.exists(dir)) Files.createDirectories(dir);
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) extension = original.substring(dot);
        String filename = UUID.randomUUID() + extension;
        Files.copy(file.getInputStream(), dir.resolve(filename));
        return "uploads/" + filename;
    }

    private String getOriginalFilename(MultipartFile file) {
        String name = file.getOriginalFilename();
        return (name != null && !name.isBlank()) ? name : file.getName();
    }

    private void deleteFile(String fichierUrl) {
        if (fichierUrl == null || fichierUrl.isBlank()) return;
        try {
            String fileName = Paths.get(fichierUrl).getFileName().toString();
            Files.deleteIfExists(Paths.get(uploadDir, fileName));
        } catch (IOException ignored) {}
    }

    public void notifyParents(Long classeId, String titre) {
        List<EleveEntity> eleves = eleveRepository.findByClasse_Id(classeId);
        eleves.stream()
            .flatMap(e -> e.getParents().stream())
            .map(ParentEntity::getEmail)
            .distinct()
            .filter(email -> email != null)
            .forEach(email -> emailService.sendSimpleEmail(email,
                "Nouveau devoir: " + titre,
                "Un nouveau devoir a été publié: " + titre));
    }

    private void checkOwnership(DevoirEntity d, Authentication auth) {
        String role = getRole(auth);
        if ("ROLE_ADMIN".equals(role)) return;
        if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            boolean ownerByAuthor = d.getEnseignant() != null
                && Objects.equals(d.getEnseignant().getId(), enseignant.getId());
            // Avec ManyToMany : vérifier que l'enseignant est dans la liste de la classe
            boolean ownerByClasse = d.getClasse() != null
                && d.getClasse().hasEnseignant(enseignant.getId());
            if (!ownerByAuthor && !ownerByClasse) {
                throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier ce devoir");
            }
            return;
        }
        throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier ce devoir");
    }

    private void validateWriteRole(Authentication auth) {
        String role = getRole(auth);
        if (!"ROLE_ADMIN".equals(role) && !"ROLE_ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à créer un devoir");
        }
    }

    private EnseignantEntity getCurrentEnseignant(Authentication auth) {
        UserEntity user = userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        if (user instanceof EnseignantEntity enseignant) {
            return enseignant;
        }
        throw new AccessDeniedException("Utilisateur enseignant requis");
    }

    private void assertTeacherCanPublishInClasse(EnseignantEntity enseignant, ClasseEntity classe) {
        if (classe == null) return;
        // Avec ManyToMany : vérifier que l'enseignant est dans la liste
        if (!classe.hasEnseignant(enseignant.getId())) {
            throw new AccessDeniedException("Vous n'êtes pas affecté à cette classe");
        }
    }

    private String getRole(Authentication auth) {
        if (auth == null) return "";
        return auth.getAuthorities().stream().map(a -> a.getAuthority()).findFirst().orElse("");
    }

    private DevoirDTO toDTO(DevoirEntity d) {
        DevoirDTO dto = new DevoirDTO();
        dto.setId(d.getId());
        dto.setTitre(d.getTitre());
        dto.setDescription(d.getDescription());
        dto.setDateRemise(d.getDateRemise());
        dto.setFichierUrl(d.getFichierUrl());
        dto.setFichierNomOriginal(d.getFichierNomOriginal());
        if (d.getClasse() != null) {
            DevoirDTO.ClasseInfo ci = new DevoirDTO.ClasseInfo();
            ci.setId(d.getClasse().getId()); ci.setNom(d.getClasse().getNom());
            dto.setClasse(ci);
        }
        if (d.getMatiere() != null) {
            DevoirDTO.MatiereInfo mi = new DevoirDTO.MatiereInfo();
            mi.setId(d.getMatiere().getId()); mi.setNom(d.getMatiere().getNom());
            dto.setMatiere(mi);
        }
        if (d.getEnseignant() != null) {
            DevoirDTO.EnseignantInfo ei = new DevoirDTO.EnseignantInfo();
            ei.setId(d.getEnseignant().getId());
            ei.setNom(d.getEnseignant().getNom());
            ei.setPrenom(d.getEnseignant().getPrenom());
            dto.setEnseignant(ei);
        }
        return dto;
    }
}
