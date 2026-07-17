package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.TravailDemandeDTO;
import com.example.EcolePrimaire.services.TravailDemandeService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/travaux-demandes")
public class TravailDemandeController {

    private final TravailDemandeService travailDemandeService;

    public TravailDemandeController(TravailDemandeService travailDemandeService) {
        this.travailDemandeService = travailDemandeService;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CONSULTATION
    // ═══════════════════════════════════════════════════════════════════════════

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'PARENT')")
    public ResponseEntity<List<TravailDemandeDTO>> getAll(
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication auth
    ) {
        return ResponseEntity.ok(travailDemandeService.findAll(classeId, date, auth));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'PARENT')")
    public ResponseEntity<TravailDemandeDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(travailDemandeService.findById(id));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CRÉATION
    // ═══════════════════════════════════════════════════════════════════════════

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<?> create(
            @RequestParam String titre,
            @RequestParam(required = false) String description,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) Long matiereId,
            Authentication auth
    ) {
        try {
            TravailDemandeDTO created = travailDemandeService.create(
                    titre, description, date, classeId, matiereId, auth
            );
            return ResponseEntity.ok(created);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MODIFICATION
    // ═══════════════════════════════════════════════════════════════════════════

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<?> update(
            @PathVariable Long id,
            @RequestParam String titre,
            @RequestParam(required = false) String description,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) Long matiereId
    ) {
        try {
            TravailDemandeDTO updated = travailDemandeService.update(
                    id, titre, description, date, classeId, matiereId
            );
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // SUPPRESSION
    // ═══════════════════════════════════════════════════════════════════════════

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            travailDemandeService.delete(id);
            return ResponseEntity.ok(Map.of("message", "Travail demandé supprimé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }
}
