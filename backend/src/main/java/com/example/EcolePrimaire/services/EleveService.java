package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.EleveDTO;
import com.example.EcolePrimaire.DTO.EleveDetailDTO;
import com.example.EcolePrimaire.DTO.ImportResultDTO;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.opencsv.CSVReader;

import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EleveService {

    private final EleveRepository eleveRepository;
    private final ClasseRepository classeRepository;
    private final ParentRepository parentRepository;
    private final UserRepository userRepository;
    private final NoteRepository noteRepository;
    private final AbsenceRepository absenceRepository;
    private final EmploiDeTempsRepository emploiDeTempsRepository;

    public EleveService(EleveRepository eleveRepository,
                        ClasseRepository classeRepository,
                        ParentRepository parentRepository,
                        UserRepository userRepository,
                        NoteRepository noteRepository,
                        AbsenceRepository absenceRepository,
                        EmploiDeTempsRepository emploiDeTempsRepository) {
        this.eleveRepository = eleveRepository;
        this.classeRepository = classeRepository;
        this.parentRepository = parentRepository;
        this.userRepository = userRepository;
        this.noteRepository = noteRepository;
        this.absenceRepository = absenceRepository;
        this.emploiDeTempsRepository = emploiDeTempsRepository;
    }

    @Transactional(readOnly = true)
    public List<EleveDTO> findAll(String search, Long classeId, Authentication auth) {
        UserEntity currentUser = getCurrentUser(auth);
        List<EleveEntity> all = scopeElevesForUser(currentUser, eleveRepository.findAll());
        if (classeId != null) {
            all = all.stream()
                .filter(e -> e.getClasse() != null && e.getClasse().getId().equals(classeId))
                .collect(Collectors.toList());
        }
        if (search != null && !search.isBlank()) {
            String q = search.toLowerCase();
            all = all.stream()
                .filter(e -> (e.getNom() != null && e.getNom().toLowerCase().contains(q))
                    || (e.getPrenom() != null && e.getPrenom().toLowerCase().contains(q))
                    || (e.getMatricule() != null && e.getMatricule().toLowerCase().contains(q)))
                .collect(Collectors.toList());
        }
        return all.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EleveDetailDTO findById(Long id, Authentication auth) {
        EleveEntity e = eleveRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + id));
        UserEntity currentUser = getCurrentUser(auth);
        if (!canAccessEleve(currentUser, e)) {
            throw new AccessDeniedException("Accès non autorisé");
        }
        return toDetailDTO(e);
    }

    @Transactional
    public EleveDTO create(Map<String, Object> req) {
        EleveEntity e = new EleveEntity();
        fillFromMap(e, req);
        checkMatriculeUnique(null, e.getMatricule());
        return toDTO(eleveRepository.save(e));
    }

    @Transactional
    public EleveDTO update(Long id, Map<String, Object> req) {
        EleveEntity e = eleveRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + id));
        if (req.containsKey("matricule")) {
            String newMatricule = normalizeMatricule(req.get("matricule"));
            checkMatriculeUnique(id, newMatricule);
        }
        fillFromMap(e, req);
        return toDTO(eleveRepository.save(e));
    }

    public void delete(Long id) {
        if (!eleveRepository.existsById(id)) {
            throw new ResourceNotFoundException("Élève non trouvé: " + id);
        }
        eleveRepository.deleteById(id);
    }

    @Transactional
    public EleveDTO changeClasse(Long id, Long classeId) {
        EleveEntity e = eleveRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + id));
        ClasseEntity classe = classeRepository.findById(classeId)
            .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId));
        e.setClasse(classe);
        return toDTO(eleveRepository.save(e));
    }

    @Transactional
    public EleveDTO linkParents(Long id, List<Long> parentIds) {
        EleveEntity e = eleveRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + id));
        List<ParentEntity> parents = parentIds.stream()
            .map(pid -> parentRepository.findById(pid)
                .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + pid)))
            .collect(Collectors.toList());
        e.setParents(parents);
        return toDTO(eleveRepository.save(e));
    }

    @Transactional
    public ImportResultDTO importEleves(MultipartFile file) throws Exception {
        String filename = file.getOriginalFilename();
        if (filename != null && filename.endsWith(".xlsx")) {
            return importFromExcel(file);
        } else if (filename != null && filename.endsWith(".csv")) {
            return importFromCSV(file);
        } else {
            throw new IllegalArgumentException("Format non supporté (.xlsx ou .csv requis)");
        }
    }

    // ─── helpers ────────────────────────────────────────────────────────────

    private void fillFromMap(EleveEntity e, Map<String, Object> req) {
        if (req.containsKey("nom")) e.setNom((String) req.get("nom"));
        if (req.containsKey("prenom")) e.setPrenom((String) req.get("prenom"));
        if (req.containsKey("adresse")) e.setAdresse((String) req.get("adresse"));
        if (req.containsKey("sexe")) e.setSexe((String) req.get("sexe"));
        if (req.containsKey("matricule")) e.setMatricule(normalizeMatricule(req.get("matricule")));
        if (req.containsKey("dateNaissance") && req.get("dateNaissance") != null) {
            e.setDateNaissance(LocalDate.parse((String) req.get("dateNaissance")));
        }
        if (req.containsKey("classeId") && req.get("classeId") != null) {
            Long classeId = Long.valueOf(req.get("classeId").toString());
            ClasseEntity classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new ResourceNotFoundException("Classe non trouvée: " + classeId));
            e.setClasse(classe);
        }
        if (req.containsKey("parentIds") && req.get("parentIds") != null) {
            @SuppressWarnings("unchecked")
            List<Integer> pids = (List<Integer>) req.get("parentIds");
            List<ParentEntity> parents = pids.stream()
                .map(pid -> parentRepository.findById(pid.longValue())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent non trouvé: " + pid)))
                .collect(Collectors.toList());
            e.setParents(parents);
        }
    }

    private void checkMatriculeUnique(Long excludeId, String matricule) {
        if (matricule == null || matricule.isBlank()) return;
        eleveRepository.findAll().stream()
            .filter(e -> matricule.equals(e.getMatricule())
                && (excludeId == null || !e.getId().equals(excludeId)))
            .findFirst()
            .ifPresent(e -> { throw new ConflictException("Matricule déjà utilisé: " + matricule); });
    }

    private ImportResultDTO importFromExcel(MultipartFile file) throws Exception {
        ImportResultDTO result = new ImportResultDTO();
        List<String> errors = new ArrayList<>();
        int imported = 0;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            // Expected headers: matricule, nom, prenom, dateNaissance, sexe, adresse, classeId, parentIds
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // skip header
                try {
                    EleveEntity e = buildEleveFromRow(row, fmt, errors, row.getRowNum());
                    if (e != null) {
                        eleveRepository.save(e);
                        imported++;
                    }
                } catch (Exception ex) {
                    errors.add("Ligne " + (row.getRowNum() + 1) + ": " + ex.getMessage());
                }
            }
        }
        result.setImported(imported);
        result.setErrors(errors);
        return result;
    }

    private ImportResultDTO importFromCSV(MultipartFile file) throws Exception {
        ImportResultDTO result = new ImportResultDTO();
        List<String> errors = new ArrayList<>();
        int imported = 0;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        int rowNum = 0;

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            String[] line;
            reader.readNext(); // skip header
            while ((line = reader.readNext()) != null) {
                rowNum++;
                try {
                    EleveEntity e = buildEleveFromCsvRow(line, fmt, errors, rowNum);
                    if (e != null) {
                        eleveRepository.save(e);
                        imported++;
                    }
                } catch (Exception ex) {
                    errors.add("Ligne " + (rowNum + 1) + ": " + ex.getMessage());
                }
            }
        }
        result.setImported(imported);
        result.setErrors(errors);
        return result;
    }

    private EleveEntity buildEleveFromRow(Row row, DateTimeFormatter fmt, List<String> errors, int rowNum) {
        // Columns: 0=matricule, 1=nom, 2=prenom, 3=dateNaissance, 4=sexe, 5=adresse, 6=classeId, 7=parentIds
        String matricule = getCellString(row, 0);
        String nom = getCellString(row, 1);
        String prenom = getCellString(row, 2);
        String dateStr = getCellString(row, 3);
        String sexe = getCellString(row, 4);
        String adresse = getCellString(row, 5);
        String classeIdStr = getCellString(row, 6);
        String parentIdsStr = getCellString(row, 7);

        return buildEleve(matricule, nom, prenom, dateStr, sexe, adresse, classeIdStr, parentIdsStr, fmt, errors, rowNum);
    }

    private EleveEntity buildEleveFromCsvRow(String[] line, DateTimeFormatter fmt, List<String> errors, int rowNum) {
        if (line.length < 3) {
            errors.add("Ligne " + (rowNum + 1) + ": données insuffisantes");
            return null;
        }
        String matricule = line.length > 0 ? line[0].trim() : "";
        String nom = line.length > 1 ? line[1].trim() : "";
        String prenom = line.length > 2 ? line[2].trim() : "";
        String dateStr = line.length > 3 ? line[3].trim() : "";
        String sexe = line.length > 4 ? line[4].trim() : "";
        String adresse = line.length > 5 ? line[5].trim() : "";
        String classeIdStr = line.length > 6 ? line[6].trim() : "";
        String parentIdsStr = line.length > 7 ? line[7].trim() : "";

        return buildEleve(matricule, nom, prenom, dateStr, sexe, adresse, classeIdStr, parentIdsStr, fmt, errors, rowNum);
    }

    private EleveEntity buildEleve(String matricule, String nom, String prenom, String dateStr,
                                    String sexe, String adresse, String classeIdStr, String parentIdsStr,
                                    DateTimeFormatter fmt, List<String> errors, int rowNum) {
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()) {
            errors.add("Ligne " + (rowNum + 1) + ": nom et prénom obligatoires");
            return null;
        }

        // Check duplicate matricule
        String normalizedMatricule = normalizeMatricule(matricule);
        if (normalizedMatricule != null) {
            boolean exists = eleveRepository.findAll().stream()
                .anyMatch(e -> normalizedMatricule.equals(e.getMatricule()));
            if (exists) {
                errors.add("Ligne " + (rowNum + 1) + ": matricule '" + normalizedMatricule + "' déjà utilisé");
                return null;
            }
        }

        EleveEntity e = new EleveEntity();
        e.setMatricule(normalizedMatricule);
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setSexe(sexe);
        e.setAdresse(adresse);

        if (dateStr != null && !dateStr.isBlank()) {
            try {
                e.setDateNaissance(LocalDate.parse(dateStr, fmt));
            } catch (Exception ex) {
                errors.add("Ligne " + (rowNum + 1) + ": format date invalide (attendu YYYY-MM-DD)");
                return null;
            }
        }

        if (classeIdStr != null && !classeIdStr.isBlank()) {
            try {
                Long classeId = Long.parseLong(classeIdStr.trim());
                Optional<ClasseEntity> classe = classeRepository.findById(classeId);
                if (classe.isEmpty()) {
                    errors.add("Ligne " + (rowNum + 1) + ": classeId " + classeId + " introuvable");
                    return null;
                }
                e.setClasse(classe.get());
            } catch (NumberFormatException ex) {
                errors.add("Ligne " + (rowNum + 1) + ": classeId invalide");
                return null;
            }
        }

        if (parentIdsStr != null && !parentIdsStr.isBlank()) {
            List<ParentEntity> parents = new ArrayList<>();
            for (String pidStr : parentIdsStr.split(";")) {
                try {
                    Long pid = Long.parseLong(pidStr.trim());
                    Optional<ParentEntity> parent = parentRepository.findById(pid);
                    if (parent.isEmpty()) {
                        errors.add("Ligne " + (rowNum + 1) + ": parentId " + pid + " introuvable");
                        return null;
                    }
                    parents.add(parent.get());
                } catch (NumberFormatException ex) {
                    errors.add("Ligne " + (rowNum + 1) + ": parentId invalide: " + pidStr);
                    return null;
                }
            }
            e.setParents(parents);
        }

        return e;
    }

    private String getCellString(Row row, int col) {
        Cell cell = row.getCell(col);
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> "";
        };
    }

    private String normalizeMatricule(Object raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.toString().trim();
        return value.isEmpty() ? null : value;
    }

    private UserEntity getCurrentUser(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new AccessDeniedException("Accès refusé");
        }
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private List<EleveEntity> scopeElevesForUser(UserEntity user, List<EleveEntity> eleves) {
        String role = normalizeRole(user.getRole());
        if ("ADMIN".equals(role)) {
            return eleves;
        }
        if ("ENSEIGNANT".equals(role)) {
            if (!(user instanceof EnseignantEntity enseignant)) {
                throw new AccessDeniedException("Utilisateur enseignant requis");
            }
            Set<Long> allowedClassIds = resolveTeacherClassIds(enseignant);
            return eleves.stream()
                .filter(e -> e.getClasse() != null
                    && e.getClasse().getId() != null
                    && allowedClassIds.contains(e.getClasse().getId()))
                .collect(Collectors.toList());
        }
        if ("PARENT".equals(role)) {
            return eleves.stream()
                .filter(e -> e.getParents().stream().anyMatch(p -> p.getId().equals(user.getId())))
                .collect(Collectors.toList());
        }
        throw new AccessDeniedException("Rôle non autorisé");
    }

    private boolean canAccessEleve(UserEntity user, EleveEntity eleve) {
        return scopeElevesForUser(user, List.of(eleve)).size() == 1;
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

    private EleveDTO toDTO(EleveEntity e) {
        EleveDTO dto = new EleveDTO();
        dto.setId(e.getId());
        dto.setNom(e.getNom());
        dto.setPrenom(e.getPrenom());
        dto.setDateNaissance(e.getDateNaissance());
        dto.setSexe(e.getSexe());
        dto.setAdresse(e.getAdresse());
        dto.setMatricule(e.getMatricule());
        if (e.getClasse() != null) {
            EleveDTO.ClasseInfo ci = new EleveDTO.ClasseInfo();
            ci.setId(e.getClasse().getId());
            ci.setNom(e.getClasse().getNom());
            dto.setClasse(ci);
        }
        dto.setParents(e.getParents().stream().map(p -> {
            EleveDTO.ParentInfo pi = new EleveDTO.ParentInfo();
            pi.setId(p.getId());
            pi.setNom(p.getNom());
            pi.setPrenom(p.getPrenom());
            return pi;
        }).collect(Collectors.toList()));
        return dto;
    }

    private EleveDetailDTO toDetailDTO(EleveEntity e) {
        EleveDetailDTO dto = new EleveDetailDTO();
        dto.setId(e.getId());
        dto.setNom(e.getNom());
        dto.setPrenom(e.getPrenom());
        dto.setDateNaissance(e.getDateNaissance());
        dto.setSexe(e.getSexe());
        dto.setAdresse(e.getAdresse());
        dto.setMatricule(e.getMatricule());
        if (e.getClasse() != null) {
            EleveDTO.ClasseInfo ci = new EleveDTO.ClasseInfo();
            ci.setId(e.getClasse().getId());
            ci.setNom(e.getClasse().getNom());
            dto.setClasse(ci);
        }
        dto.setParents(e.getParents().stream().map(p -> {
            EleveDTO.ParentInfo pi = new EleveDTO.ParentInfo();
            pi.setId(p.getId());
            pi.setNom(p.getNom());
            pi.setPrenom(p.getPrenom());
            return pi;
        }).collect(Collectors.toList()));

        // Last 5 notes sorted by date desc
        List<EleveDetailDTO.NoteDTO> notes = noteRepository
            .findByEleveIdOrderByDateDesc(e.getId(), PageRequest.of(0, 5))
            .stream().map(n -> {
                EleveDetailDTO.NoteDTO nd = new EleveDetailDTO.NoteDTO();
                nd.setId(n.getId());
                nd.setValeur(n.getValeur());
                nd.setType(n.getType());
                nd.setCoefficient(n.getCoefficient());
                nd.setDate(n.getDate());
                nd.setMatiere(n.getMatiere() != null ? n.getMatiere().getNom() : null);
                return nd;
            }).collect(Collectors.toList());
        dto.setLastNotes(notes);
        dto.setAbsenceCount(absenceRepository.countByEleveId(e.getId()));
        return dto;
    }
}
