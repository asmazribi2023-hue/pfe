package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.NoteDTO;
import com.example.EcolePrimaire.DTO.NoteRequest;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.*;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.BaseDirection;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final EleveRepository eleveRepository;
    private final MatiereRepository matiereRepository;
    private final ClasseRepository classeRepository;
    private final EmploiDeTempsRepository emploiDeTempsRepository;
    private final UserRepository userRepository;

    public NoteService(NoteRepository noteRepository,
                       EleveRepository eleveRepository,
                       MatiereRepository matiereRepository,
                       ClasseRepository classeRepository,
                       EmploiDeTempsRepository emploiDeTempsRepository,
                       UserRepository userRepository) {
        this.noteRepository = noteRepository;
        this.eleveRepository = eleveRepository;
        this.matiereRepository = matiereRepository;
        this.classeRepository = classeRepository;
        this.emploiDeTempsRepository = emploiDeTempsRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<NoteDTO> findAll(Long classeId, Long matiereId, Long eleveId, Authentication auth) {
        String role = getRole(auth);
        String email = auth == null ? null : auth.getName();

        List<NoteEntity> notes;

        if ("ROLE_PARENT".equals(role)) {
            // Parent sees only their children's notes
            ParentEntity parent = (ParentEntity) userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
            List<EleveEntity> children = eleveRepository.findByParentsContaining(parent);
            List<Long> childIds = children.stream().map(EleveEntity::getId).collect(Collectors.toList());
            notes = noteRepository.findAll().stream()
                .filter(n -> childIds.contains(n.getEleve().getId()))
                .collect(Collectors.toList());
        } else if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            Set<Long> classIds = resolveTeacherClassIds(enseignant);
            notes = noteRepository.findAll().stream()
                .filter(n -> n.getEleve().getClasse() != null && classIds.contains(n.getEleve().getClasse().getId()))
                .collect(Collectors.toList());
        } else if ("ROLE_ADMIN".equals(role)) {
            notes = noteRepository.findAll();
        } else {
            throw new AccessDeniedException("Accès non autorisé");
        }

        // Apply filters
        if (classeId != null) notes = notes.stream()
            .filter(n -> n.getEleve().getClasse() != null && classeId.equals(n.getEleve().getClasse().getId()))
            .collect(Collectors.toList());
        if (matiereId != null) notes = notes.stream()
            .filter(n -> n.getMatiere() != null && matiereId.equals(n.getMatiere().getId()))
            .collect(Collectors.toList());
        if (eleveId != null) notes = notes.stream()
            .filter(n -> eleveId.equals(n.getEleve().getId()))
            .collect(Collectors.toList());

        return notes.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public NoteDTO create(NoteRequest req, Authentication auth) {
        String role = getRole(auth);
        if (!"ROLE_ADMIN".equals(role) && !"ROLE_ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à créer des notes");
        }

        EleveEntity eleve = eleveRepository.findById(req.getEleveId())
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + req.getEleveId()));
        MatiereEntity matiere = matiereRepository.findById(req.getMatiereId())
            .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée: " + req.getMatiereId()));

        NoteEntity note = new NoteEntity();
        note.setEleve(eleve);
        note.setMatiere(matiere);
        note.setValeur(req.getValeur());
        note.setCoefficient(req.getCoefficient());
        note.setType(req.getType());
        note.setDate(req.getDate() != null ? req.getDate() : java.time.LocalDate.now());

        if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            if (!canTeacherGradeEleveForMatiere(enseignant, eleve, matiere)) {
                throw new AccessDeniedException("Vous n'êtes pas autorisé à noter cet élève");
            }
            note.setEnseignant(enseignant);
        }

        return toDTO(noteRepository.save(note));
    }

    @Transactional
    public NoteDTO update(Long id, NoteRequest req, Authentication auth) {
        NoteEntity note = noteRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Note non trouvée: " + id));

        checkOwnership(note, auth);

        EnseignantEntity enseignant = null;
        if ("ROLE_ENSEIGNANT".equals(getRole(auth))) {
            enseignant = getCurrentEnseignant(auth);
        }

        EleveEntity targetEleve = note.getEleve();
        MatiereEntity targetMatiere = note.getMatiere();

        if (req.getEleveId() != null) {
            targetEleve = eleveRepository.findById(req.getEleveId())
                .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé"));
        }
        if (req.getMatiereId() != null) {
            targetMatiere = matiereRepository.findById(req.getMatiereId())
                .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée"));
        }
        if (enseignant != null && !canTeacherGradeEleveForMatiere(enseignant, targetEleve, targetMatiere)) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à noter cet élève");
        }

        if (req.getEleveId() != null) {
            note.setEleve(targetEleve);
        }
        if (req.getMatiereId() != null) {
            note.setMatiere(targetMatiere);
        }
        if (req.getValeur() != null) note.setValeur(req.getValeur());
        if (req.getCoefficient() != null) note.setCoefficient(req.getCoefficient());
        if (req.getType() != null) note.setType(req.getType());
        if (req.getDate() != null) note.setDate(req.getDate());

        return toDTO(noteRepository.save(note));
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        NoteEntity note = noteRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Note non trouvée: " + id));
        checkOwnership(note, auth);
        noteRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMoyenne(Long eleveId, Authentication auth) {
        checkEleveAccess(eleveId, auth);
        List<NoteEntity> notes = noteRepository.findByEleveId(eleveId);

        Map<String, Double[]> byMatiere = new LinkedHashMap<>();
        for (NoteEntity n : notes) {
            String matNom = n.getMatiere() != null ? n.getMatiere().getNom() : "Inconnue";
            byMatiere.computeIfAbsent(matNom, k -> new Double[]{0.0, 0.0});
            double coeff = n.getCoefficient() != null ? n.getCoefficient() : 1.0;
            byMatiere.get(matNom)[0] += n.getValeur() * coeff;
            byMatiere.get(matNom)[1] += coeff;
        }

        List<Map<String, Object>> matiereAverages = new ArrayList<>();
        double totalWeighted = 0, totalCoeff = 0;
        for (Map.Entry<String, Double[]> e : byMatiere.entrySet()) {
            double avg = e.getValue()[1] > 0 ? e.getValue()[0] / e.getValue()[1] : 0;
            matiereAverages.add(Map.of("matiere", e.getKey(), "moyenne", Math.round(avg * 100.0) / 100.0));
            totalWeighted += e.getValue()[0];
            totalCoeff += e.getValue()[1];
        }

        double general = totalCoeff > 0 ? totalWeighted / totalCoeff : 0;
        return Map.of(
            "eleveId", eleveId,
            "matiereAverages", matiereAverages,
            "moyenneGenerale", Math.round(general * 100.0) / 100.0
        );
    }

    @Transactional(readOnly = true)
    public byte[] generateBulletin(Long eleveId, Authentication auth) throws Exception {
        checkEleveAccess(eleveId, auth);

        EleveEntity eleve = eleveRepository.findById(eleveId)
            .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
        List<NoteEntity> notesEleve = noteRepository.findByEleveId(eleveId);

        List<NoteEntity> notesClasse = new ArrayList<>();
        if (eleve.getClasse() != null) {
            for (EleveEntity e : eleveRepository.findByClasse_Id(eleve.getClasse().getId())) {
                notesClasse.addAll(noteRepository.findByEleveId(e.getId()));
            }
        }
        int nbEleves = eleve.getClasse() != null
            ? eleveRepository.findByClasse_Id(eleve.getClasse().getId()).size() : 0;

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfDocument pdf = new PdfDocument(new PdfWriter(baos));
        pdf.setDefaultPageSize(PageSize.A4);
        Document doc = new Document(pdf);
        doc.setMargins(30, 30, 30, 30);

        PdfFont bold   = PdfFontFactory.createFont(
            com.itextpdf.io.font.constants.StandardFonts.HELVETICA_BOLD,
            com.itextpdf.io.font.PdfEncodings.WINANSI,
            PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
        PdfFont normal = PdfFontFactory.createFont(
            com.itextpdf.io.font.constants.StandardFonts.HELVETICA,
            com.itextpdf.io.font.PdfEncodings.WINANSI,
            PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);

        DeviceRgb bleu   = new DeviceRgb(41, 98, 163);
        DeviceRgb bleuBg = new DeviceRgb(219, 234, 254);
        DeviceRgb grisBg = new DeviceRgb(243, 244, 246);
        DeviceRgb blanc  = new DeviceRgb(255, 255, 255);
        DeviceRgb gris   = new DeviceRgb(100, 100, 100);
        DeviceRgb vert   = new DeviceRgb(22, 101, 52);
        DeviceRgb orange = new DeviceRgb(180, 83, 9);
        DeviceRgb rouge  = new DeviceRgb(185, 28, 28);

        // ── TITRE ──────────────────────────────────────────────────────────
        doc.add(new Paragraph("BULLETIN DE NOTES")
            .setFont(bold).setFontSize(20).setFontColor(bleu)
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(4));
        doc.add(new Paragraph("Ecole Primaire — Annee scolaire 2025/2026")
            .setFont(normal).setFontSize(10).setFontColor(gris)
            .setTextAlignment(TextAlignment.CENTER).setMarginBottom(20));

        // ── INFOS ELEVE ────────────────────────────────────────────────────
        Table infoTable = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
            .useAllAvailableWidth().setMarginBottom(20);
        infoTable.addCell(bCell("Eleve",
            eleve.getNom() + " " + eleve.getPrenom(), bold, normal, bleuBg));
        infoTable.addCell(bCell("Classe",
            eleve.getClasse() != null ? eleve.getClasse().getNom() : "—", bold, normal, bleuBg));
        infoTable.addCell(bCell("Nb eleves dans la classe",
            String.valueOf(nbEleves), bold, normal, bleuBg));
        doc.add(infoTable);

        // ── TABLEAU DES NOTES PAR MATIERE (TP / CONTROLE / EXAMEN) ────────
        Table t = new Table(UnitValue.createPercentArray(new float[]{3.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.5f}))
            .useAllAvailableWidth().setMarginBottom(20);

        for (String h : new String[]{"Matiere", "TP /20", "Controle /20", "Examen /20", "Moyenne /20", "Max classe", "Min classe"}) {
            t.addCell(new Cell()
                .add(new Paragraph(h).setFont(bold).setFontSize(9)
                    .setFontColor(blanc).setTextAlignment(TextAlignment.CENTER))
                .setBackgroundColor(bleu)
                .setBorder(new SolidBorder(blanc, 0.5f)).setPadding(6));
        }

        Map<String, List<NoteEntity>> notesEleveByMatiere = notesEleve.stream()
            .filter(n -> n.getMatiere() != null && n.getMatiere().getNom() != null)
            .collect(Collectors.groupingBy(n -> n.getMatiere().getNom(), LinkedHashMap::new, Collectors.toList()));

        Map<Long, List<NoteEntity>> notesClasseByEleve = notesClasse.stream()
            .collect(Collectors.groupingBy(n -> n.getEleve().getId()));

        boolean alt = false;
        for (Map.Entry<String, List<NoteEntity>> entry : notesEleveByMatiere.entrySet()) {
            DeviceRgb bg  = alt ? grisBg : blanc;
            alt = !alt;
            String matNom = entry.getKey();
            List<NoteEntity> notesMat = entry.getValue();

            Double tpAvg = averageByType(notesMat, "DEVOIR", "TP");
            Double ctrlAvg = averageByType(notesMat, "CONTROLE");
            Double examAvg = averageByType(notesMat, "EXAMEN");
            double matAvg = calculerMoyenne(notesMat);

            List<Double> moyennesMatiereClasse = computeSubjectAveragesForClass(notesClasseByEleve, matNom);
            Double max = moyennesMatiereClasse.isEmpty() ? null : moyennesMatiereClasse.stream().max(Double::compareTo).orElse(null);
            Double min = moyennesMatiereClasse.isEmpty() ? null : moyennesMatiereClasse.stream().min(Double::compareTo).orElse(null);

            t.addCell(noteCell(matNom, normal, 9, bg, TextAlignment.LEFT));
            t.addCell(noteCell(formatNullable(tpAvg), normal, 9, bg, TextAlignment.CENTER));
            t.addCell(noteCell(formatNullable(ctrlAvg), normal, 9, bg, TextAlignment.CENTER));
            t.addCell(noteCell(formatNullable(examAvg), normal, 9, bg, TextAlignment.CENTER));
            t.addCell(new Cell()
                .add(new Paragraph(String.format("%.2f", matAvg))
                    .setFont(bold).setFontSize(10)
                    .setFontColor(matAvg >= 14 ? vert : (matAvg >= 10 ? orange : rouge))
                    .setTextAlignment(TextAlignment.CENTER))
                .setBackgroundColor(bg)
                .setBorder(new SolidBorder(new DeviceRgb(200,200,200), 0.5f)).setPadding(5));
            t.addCell(noteCell(formatNullable(max), normal, 9, bg, TextAlignment.CENTER));
            t.addCell(noteCell(formatNullable(min), normal, 9, bg, TextAlignment.CENTER));
        }
        if (notesEleveByMatiere.isEmpty()) {
            t.addCell(new Cell(1, 7)
                .add(new Paragraph("Aucune note disponible.")
                    .setFont(normal).setFontSize(10).setTextAlignment(TextAlignment.CENTER))
                .setBorder(new SolidBorder(0.5f)).setPadding(10));
        }
        doc.add(t);

        // ── MOYENNES GLOBALES ──────────────────────────────────────────────
        double moyEleve  = calculerMoyenne(notesEleve);
        double maxClasse = calculerMaxClasse(notesClasse, nbEleves);
        double minClasse = calculerMinClasse(notesClasse, nbEleves);

        Table moyTable = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
            .useAllAvailableWidth().setMarginBottom(24);
        moyTable.addCell(bCell("Moyenne generale eleve",
            String.format("%.2f / 20", moyEleve), bold, bold, bleuBg));
        moyTable.addCell(bCell("Max moyenne classe",
            String.format("%.2f / 20", maxClasse), bold, normal, grisBg));
        moyTable.addCell(bCell("Min moyenne classe",
            String.format("%.2f / 20", minClasse), bold, normal, grisBg));
        doc.add(moyTable);

        // ── SIGNATURES ─────────────────────────────────────────────────────
        Table sigTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
            .useAllAvailableWidth();
        sigTable.addCell(new Cell()
            .add(new Paragraph("Signature du directeur").setFont(bold).setFontSize(9))
            .add(new Paragraph("\n\n\n").setFontSize(8))
            .setBorder(new SolidBorder(0.5f)).setPadding(10));
        sigTable.addCell(new Cell()
            .add(new Paragraph("Signature du parent").setFont(bold).setFontSize(9))
            .add(new Paragraph("\n\n\n").setFontSize(8))
            .setBorder(new SolidBorder(0.5f)).setPadding(10));
        doc.add(sigTable);

        doc.add(new Paragraph("Document genere le " +
            java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")))
            .setFont(normal).setFontSize(8).setFontColor(gris)
            .setTextAlignment(TextAlignment.RIGHT).setMarginTop(10));

        doc.close();
        return baos.toByteArray();
    }

    // ── Helpers PDF ────────────────────────────────────────────────────────

    private Cell bCell(String label, String value, PdfFont lf, PdfFont vf, DeviceRgb bg) {
        return new Cell()
            .add(new Paragraph(label).setFont(lf).setFontSize(8)
                .setFontColor(new DeviceRgb(80,80,80)))
            .add(new Paragraph(value).setFont(vf).setFontSize(11))
            .setBackgroundColor(bg)
            .setBorder(new SolidBorder(new DeviceRgb(200,200,200), 0.5f))
            .setPadding(8);
    }

    private Cell noteCell(String text, PdfFont font, float size, DeviceRgb bg, TextAlignment align) {
        return new Cell()
            .add(new Paragraph(text).setFont(font).setFontSize(size).setTextAlignment(align))
            .setBackgroundColor(bg)
            .setBorder(new SolidBorder(new DeviceRgb(200,200,200), 0.5f))
            .setPadding(5);
    }

    private String formatNullable(Double value) {
        return value == null ? "—" : String.format("%.2f", value);
    }

    // ── Calculs statistiques ───────────────────────────────────────────────

    private Float getNoteForMatiere(List<NoteEntity> notes, String cle) {
        return notes.stream()
            .filter(n -> n.getMatiere() != null && matchMatiere(n.getMatiere().getNom(), cle))
            .map(NoteEntity::getValeur)
            .findFirst().orElse(null);
    }

    private Float getMaxForMatiere(List<NoteEntity> notes, String cle) {
        return notes.stream()
            .filter(n -> n.getMatiere() != null && matchMatiere(n.getMatiere().getNom(), cle))
            .map(NoteEntity::getValeur)
            .filter(Objects::nonNull)
            .max(Float::compareTo).orElse(null);
    }

    private Float getMinForMatiere(List<NoteEntity> notes, String cle) {
        return notes.stream()
            .filter(n -> n.getMatiere() != null && matchMatiere(n.getMatiere().getNom(), cle))
            .map(NoteEntity::getValeur)
            .filter(Objects::nonNull)
            .min(Float::compareTo).orElse(null);
    }

    /**
     * Correspondance flexible : nom BDD contient la clé ou vice-versa (insensible à la casse).
     * Ex: cle="Français" → matière "Français" ou "Langue Française" → match
     *     cle="Math"     → matière "Mathématiques" → match
     *     cle="Anglais"  → matière "Anglais" ou "Langue Anglaise" → match
     */
    private boolean matchMatiere(String nomBdd, String cle) {
        if (nomBdd == null || cle == null) return false;
        String n = nomBdd.toLowerCase().trim();
        String c = cle.toLowerCase().trim();
        return n.contains(c) || c.contains(n);
    }

    private double calculerMoyenne(List<NoteEntity> notes) {
        if (notes.isEmpty()) return 0;
        double sum = 0; double coeff = 0;
        for (NoteEntity n : notes) {
            double c = n.getCoefficient() != null ? n.getCoefficient() : 1.0;
            sum += n.getValeur() * c; coeff += c;
        }
        return coeff > 0 ? Math.round((sum / coeff) * 100.0) / 100.0 : 0;
    }

    private Double averageByType(List<NoteEntity> notes, String... types) {
        Set<String> accepted = Arrays.stream(types)
            .filter(Objects::nonNull)
            .map(s -> s.trim().toUpperCase(Locale.ROOT))
            .collect(Collectors.toSet());

        List<NoteEntity> filtered = notes.stream()
            .filter(n -> n.getType() != null && accepted.contains(n.getType().trim().toUpperCase(Locale.ROOT)))
            .collect(Collectors.toList());

        if (filtered.isEmpty()) {
            return null;
        }
        return calculerMoyenne(filtered);
    }

    private List<Double> computeSubjectAveragesForClass(Map<Long, List<NoteEntity>> notesClasseByEleve, String matNom) {
        return notesClasseByEleve.values().stream()
            .map(notes -> notes.stream()
                .filter(n -> n.getMatiere() != null && matchMatiere(n.getMatiere().getNom(), matNom))
                .collect(Collectors.toList()))
            .filter(list -> !list.isEmpty())
            .map(this::calculerMoyenne)
            .collect(Collectors.toList());
    }

    private double calculerMoyenneDomaine(List<NoteEntity> notes, String[] cles) {
        List<NoteEntity> filtered = notes.stream()
            .filter(n -> n.getMatiere() != null && java.util.Arrays.stream(cles)
                .anyMatch(c -> matchMatiere(n.getMatiere().getNom(), c)))
            .collect(Collectors.toList());
        return calculerMoyenne(filtered);
    }

    private double calculerMoyenneClasse(List<NoteEntity> notesClasse, int nbEleves) {
        if (nbEleves == 0 || notesClasse.isEmpty()) return 0;
        // Grouper par élève, calculer moyenne de chaque élève, puis moyenne des moyennes
        Map<Long, List<NoteEntity>> byEleve = notesClasse.stream()
            .collect(Collectors.groupingBy(n -> n.getEleve().getId()));
        double sum = byEleve.values().stream().mapToDouble(this::calculerMoyenne).sum();
        return Math.round((sum / byEleve.size()) * 100.0) / 100.0;
    }

    private double calculerMaxClasse(List<NoteEntity> notesClasse, int nbEleves) {
        if (nbEleves == 0 || notesClasse.isEmpty()) return 0;
        Map<Long, List<NoteEntity>> byEleve = notesClasse.stream()
            .collect(Collectors.groupingBy(n -> n.getEleve().getId()));
        return byEleve.values().stream().mapToDouble(this::calculerMoyenne).max().orElse(0);
    }

    private double calculerMinClasse(List<NoteEntity> notesClasse, int nbEleves) {
        if (nbEleves == 0 || notesClasse.isEmpty()) return 0;
        Map<Long, List<NoteEntity>> byEleve = notesClasse.stream()
            .collect(Collectors.groupingBy(n -> n.getEleve().getId()));
        return byEleve.values().stream().mapToDouble(this::calculerMoyenne).min().orElse(0);
    }

    // ─── helpers ────────────────────────────────────────────────────────────

    private void checkOwnership(NoteEntity note, Authentication auth) {
        String role = getRole(auth);
        if ("ROLE_ADMIN".equals(role)) {
            return;
        }

        if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity current = getCurrentEnseignant(auth);
            boolean ownerByTeacher = note.getEnseignant() != null
                && current.getId().equals(note.getEnseignant().getId());
            boolean ownerByClass = canTeacherGradeEleveForMatiere(current, note.getEleve(), note.getMatiere());
            if (!ownerByTeacher && !ownerByClass) {
                throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier cette note");
            }
            return;
        }

        throw new AccessDeniedException("Vous n'êtes pas autorisé à modifier cette note");
    }

    private void checkEleveAccess(Long eleveId, Authentication auth) {
        String role = getRole(auth);
        if ("ROLE_ADMIN".equals(role)) {
            return;
        }

        if ("ROLE_PARENT".equals(role)) {
            ParentEntity parent = (ParentEntity) userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
            List<EleveEntity> children = eleveRepository.findByParentsContaining(parent);
            boolean isChild = children.stream().anyMatch(e -> e.getId().equals(eleveId));
            if (!isChild) {
                throw new AccessDeniedException("Accès non autorisé");
            }
            return;
        }

        if ("ROLE_ENSEIGNANT".equals(role)) {
            EnseignantEntity enseignant = getCurrentEnseignant(auth);
            EleveEntity eleve = eleveRepository.findById(eleveId)
                .orElseThrow(() -> new ResourceNotFoundException("Élève non trouvé: " + eleveId));
            if (!canTeacherAccessEleve(enseignant, eleve)) {
                throw new AccessDeniedException("Accès non autorisé");
            }
            return;
        }

        throw new AccessDeniedException("Accès non autorisé");
    }

    private String getRole(Authentication auth) {
        if (auth == null) {
            return "";
        }
        return auth.getAuthorities().stream()
            .map(a -> a.getAuthority())
            .findFirst().orElse("");
    }

    private EnseignantEntity getCurrentEnseignant(Authentication auth) {
        UserEntity user = userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        if (user instanceof EnseignantEntity enseignant) {
            return enseignant;
        }
        throw new AccessDeniedException("Utilisateur enseignant requis");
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

    private boolean canTeacherAccessEleve(EnseignantEntity enseignant, EleveEntity eleve) {
        if (eleve == null || eleve.getClasse() == null || eleve.getClasse().getId() == null) {
            return false;
        }
        return resolveTeacherClassIds(enseignant).contains(eleve.getClasse().getId());
    }

    private boolean canTeacherGradeEleveForMatiere(EnseignantEntity enseignant, EleveEntity eleve, MatiereEntity matiere) {
        if (!canTeacherAccessEleve(enseignant, eleve)) {
            return false;
        }
        if (eleve.getClasse().hasEnseignant(enseignant.getId())) {
            return true;
        }
        if (matiere == null || matiere.getId() == null) {
            return false;
        }

        Long classeId = eleve.getClasse().getId();
        Long matiereId = matiere.getId();
        return emploiDeTempsRepository.findByEnseignantId(enseignant.getId()).stream()
            .anyMatch(slot -> slot.getClasse() != null
                && classeId.equals(slot.getClasse().getId())
                && slot.getMatiere() != null
                && matiereId.equals(slot.getMatiere().getId()));
    }

    private NoteDTO toDTO(NoteEntity n) {
        NoteDTO dto = new NoteDTO();
        dto.setId(n.getId());
        dto.setValeur(n.getValeur());
        dto.setType(n.getType());
        dto.setCoefficient(n.getCoefficient());
        dto.setDate(n.getDate());
        if (n.getEleve() != null) {
            NoteDTO.EleveInfo ei = new NoteDTO.EleveInfo();
            ei.setId(n.getEleve().getId());
            ei.setNom(n.getEleve().getNom());
            ei.setPrenom(n.getEleve().getPrenom());
            dto.setEleve(ei);
        }
        if (n.getMatiere() != null) {
            NoteDTO.MatiereInfo mi = new NoteDTO.MatiereInfo();
            mi.setId(n.getMatiere().getId());
            mi.setNom(n.getMatiere().getNom());
            dto.setMatiere(mi);
        }
        if (n.getEnseignant() != null) {
            NoteDTO.EnseignantInfo eni = new NoteDTO.EnseignantInfo();
            eni.setId(n.getEnseignant().getId());
            eni.setNom(n.getEnseignant().getNom());
            eni.setPrenom(n.getEnseignant().getPrenom());
            dto.setEnseignant(eni);
        }
        return dto;
    }
}
