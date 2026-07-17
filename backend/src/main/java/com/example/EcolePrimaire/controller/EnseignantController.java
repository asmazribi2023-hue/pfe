package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.EnseignantDTO;
import com.example.EcolePrimaire.DTO.EnseignantRequest;
import com.example.EcolePrimaire.services.EnseignantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/enseignants")
public class EnseignantController {

    private final EnseignantService enseignantService;

    public EnseignantController(EnseignantService enseignantService) {
        this.enseignantService = enseignantService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<EnseignantDTO>> getAll(@RequestParam(required = false) String search,
                                                       Authentication auth) {
        return ResponseEntity.ok(enseignantService.findAll(search, auth));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<EnseignantDTO> getById(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(enseignantService.findById(id, auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EnseignantDTO> create(@Valid @RequestBody EnseignantRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enseignantService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EnseignantDTO> update(@PathVariable Long id,
                                                 @Valid @RequestBody EnseignantRequest req) {
        return ResponseEntity.ok(enseignantService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        enseignantService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EnseignantDTO> toggleStatus(@PathVariable Long id,
                                                       @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(enseignantService.toggleStatus(id, body.get("active")));
    }
}
