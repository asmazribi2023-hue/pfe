package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.DevoirDTO;
import com.example.EcolePrimaire.services.DevoirService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/devoirs")
public class DevoirController {

    private static final Logger log = LoggerFactory.getLogger(DevoirController.class);

    private final DevoirService devoirService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public DevoirController(DevoirService devoirService) {
        this.devoirService = devoirService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'PARENT')")
    public ResponseEntity<List<DevoirDTO>> getAll(
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) Long matiereId,
            Authentication auth
    ) {
        return ResponseEntity.ok(devoirService.findAll(classeId, matiereId, auth));
    }

    // ─── CRÉATION ────────────────────────────────────────────────────────────────

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<?> create(
            @RequestParam("titre")                                    String titre,
            @RequestParam(value = "description",    required = false) String description,
            @RequestParam(value = "dateRemise",     required = false) String dateRemise,
            @RequestParam(value = "classeId",       required = false) Long classeId,
            @RequestParam(value = "matiereId",      required = false) Long matiereId,
            @RequestParam(value = "fichier",        required = false) MultipartFile fichier,
            Authentication auth
    ) {
        try {
            DevoirDTO saved = devoirService.create(
                    titre, description, dateRemise, classeId, matiereId, fichier, auth);
            return ResponseEntity.ok(saved);
        } catch (IOException e) {
            return ResponseEntity.status(500)
                    .body(Map.of("message", "Erreur lors de l'upload du fichier : " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // ─── MODIFICATION ────────────────────────────────────────────────────────────

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<?> update(
            @PathVariable                                             Long id,
            @RequestParam("titre")                                    String titre,
            @RequestParam(value = "description",    required = false) String description,
            @RequestParam(value = "dateRemise",     required = false) String dateRemise,
            @RequestParam(value = "classeId",       required = false) Long classeId,
            @RequestParam(value = "matiereId",      required = false) Long matiereId,
            @RequestParam(value = "fichier",        required = false) MultipartFile fichier,
            Authentication auth
    ) {
        try {
            DevoirDTO updated = devoirService.update(
                    id, titre, description, dateRemise, classeId, matiereId, fichier, auth);
            return ResponseEntity.ok(updated);
        } catch (IOException e) {
            return ResponseEntity.status(500)
                    .body(Map.of("message", "Erreur lors de l'upload du fichier : " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // ─── SUPPRESSION ─────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<?> delete(@PathVariable Long id, Authentication auth) {
        devoirService.delete(id, auth);
        return ResponseEntity.ok(Map.of("message", "Devoir supprimé avec succès"));
    }

    // ─── TÉLÉCHARGEMENT DU FICHIER ───────────────────────────────────────────────

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'ELEVE', 'PARENT')")
    public ResponseEntity<Resource> downloadFichier(@PathVariable Long id, Authentication auth) {
        DevoirDTO devoir;
        try {
            devoir = devoirService.findById(id);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }

        if (devoir.getFichierUrl() == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            // Extraire uniquement le nom du fichier depuis l'URL stockée (ex: "uploads/uuid.pdf" → "uuid.pdf")
            String storedPath = devoir.getFichierUrl();
            String fileName = Paths.get(storedPath).getFileName().toString();
            Path filePath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(fileName);

            log.info("[Download] uploadDir={}", uploadDir);
            log.info("[Download] storedPath={}", storedPath);
            log.info("[Download] fileName={}", fileName);
            log.info("[Download] filePath absolu={}", filePath);

            Resource resource = new UrlResource(filePath.toUri());

            log.info("[Download] resource.exists={} readable={}", resource.exists(), resource.isReadable());

            if (!resource.exists() || !resource.isReadable()) {
                log.warn("[Download] Fichier introuvable: {}", filePath);
                return ResponseEntity.notFound().build();
            }

            // Utiliser le nom original si disponible, sinon le nom UUID du fichier
            String filename = (devoir.getFichierNomOriginal() != null && !devoir.getFichierNomOriginal().isBlank())
                    ? devoir.getFichierNomOriginal()
                    : fileName;

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource);

        } catch (MalformedURLException e) {
            return ResponseEntity.status(500).build();
        }
    }
}