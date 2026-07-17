package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.AbsenceDTO;
import com.example.EcolePrimaire.services.AbsenceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@RestController
@RequestMapping("/absences")
public class AbsenceController {

    private final AbsenceService absenceService;

    public AbsenceController(AbsenceService absenceService) {
        this.absenceService = absenceService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<List<AbsenceDTO>> bulkUpsert(@RequestBody Map<String, Object> body, Authentication auth) {
        Long classeId = parseLong(body.get("classeId"), "classeId");
        LocalDate date = parseDate(body.get("date"), "date");
        String seance = (String) body.get("seance");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> absents = (List<Map<String, Object>>) body.getOrDefault("absents", Collections.emptyList());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(absenceService.bulkUpsert(classeId, date, seance, absents, auth));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<AbsenceDTO>> getAll(
            @RequestParam(required = false) Long eleveId,
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            Authentication auth) {
        return ResponseEntity.ok(absenceService.findAll(eleveId, classeId, dateDebut, dateFin, auth));
    }

    @GetMapping("/existing")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<AbsenceDTO>> getExisting(
            @RequestParam Long classeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam String seance,
            Authentication auth) {
        return ResponseEntity.ok(absenceService.findByClasseDateSeance(classeId, date, seance, auth));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<AbsenceDTO> update(@PathVariable Long id,
                                              @RequestBody Map<String, String> body,
                                              Authentication auth) {
        return ResponseEntity.ok(absenceService.update(id, body.get("motif"), body.get("seance"), auth));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        absenceService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    private Long parseLong(Object raw, String fieldName) {
        if (raw == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Le champ " + fieldName + " est obligatoire");
        }
        try {
            return Long.valueOf(raw.toString());
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Le champ " + fieldName + " est invalide");
        }
    }

    private LocalDate parseDate(Object raw, String fieldName) {
        if (raw == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Le champ " + fieldName + " est obligatoire");
        }
        try {
            return LocalDate.parse(raw.toString());
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Le champ " + fieldName + " doit être au format YYYY-MM-DD");
        }
    }
}
