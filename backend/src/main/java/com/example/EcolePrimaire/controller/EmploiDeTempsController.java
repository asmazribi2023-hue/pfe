package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.SlotDTO;
import com.example.EcolePrimaire.services.EmploiDeTempsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/emploi-du-temps")
public class EmploiDeTempsController {

    private final EmploiDeTempsService service;

    public EmploiDeTempsController(EmploiDeTempsService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<SlotDTO>> getAll(
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) Long enseignantId,
            Authentication auth) {
        if (enseignantId != null) return ResponseEntity.ok(service.findByEnseignant(enseignantId, auth));
        if (classeId != null) return ResponseEntity.ok(service.findByClasse(classeId, auth));
        return ResponseEntity.ok(List.of());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SlotDTO> create(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SlotDTO> update(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
