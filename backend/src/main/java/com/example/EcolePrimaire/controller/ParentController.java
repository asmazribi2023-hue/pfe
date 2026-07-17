package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.EleveDTO;
import com.example.EcolePrimaire.DTO.ParentDTO;
import com.example.EcolePrimaire.DTO.ParentRequest;
import com.example.EcolePrimaire.services.ParentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/parents")
public class ParentController {

    private final ParentService parentService;

    public ParentController(ParentService parentService) {
        this.parentService = parentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<List<ParentDTO>> getAll(@RequestParam(required = false) String search,
                                                   Authentication auth) {
        return ResponseEntity.ok(parentService.findAll(search, auth));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<ParentDTO> getById(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(parentService.findById(id, auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParentDTO> create(@Valid @RequestBody ParentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parentService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParentDTO> update(@PathVariable Long id,
                                             @Valid @RequestBody ParentRequest req) {
        return ResponseEntity.ok(parentService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        parentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParentDTO> toggleStatus(@PathVariable Long id,
                                                   @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(parentService.toggleStatus(id, body.get("active")));
    }

    @PostMapping("/{parentId}/affecter-eleve/{eleveId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> affecterEleve(@PathVariable Long parentId,
                                            @PathVariable Long eleveId) {
        parentService.affecterEleveAParent(parentId, eleveId);
        return ResponseEntity.ok(Map.of("message", "Élève affecté au parent avec succès"));
    }

    @DeleteMapping("/{parentId}/eleves/{eleveId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> retirerEleve(@PathVariable Long parentId,
                                           @PathVariable Long eleveId) {
        parentService.retirerEleveDeParent(parentId, eleveId);
        return ResponseEntity.ok(Map.of("message", "Élève retiré du parent avec succès"));
    }

    @GetMapping("/{id}/enfants")
    @PreAuthorize("hasAnyRole('ADMIN','PARENT')")
    public ResponseEntity<List<EleveDTO>> getEnfantsByParent(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(parentService.getEnfantsByParentId(id, auth));
    }
}
