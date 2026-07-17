package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.CreateFactureRequestDTO;
import com.example.EcolePrimaire.DTO.FactureDTO;
import com.example.EcolePrimaire.services.FactureService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/factures")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FactureController {

    private final FactureService factureService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<FactureDTO>> getAllFactures() {
        return ResponseEntity.ok(factureService.getAllFactures());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<FactureDTO> getFactureById(@PathVariable Long id) {
        return ResponseEntity.ok(factureService.getFactureById(id));
    }

    @GetMapping("/parent/{parentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<List<FactureDTO>> getFacturesByParent(@PathVariable Long parentId) {
        return ResponseEntity.ok(factureService.getFacturesByParent(parentId));
    }

    @GetMapping("/parent/{parentId}/en-attente")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<List<FactureDTO>> getFacturesEnAttente(@PathVariable Long parentId) {
        return ResponseEntity.ok(factureService.getFacturesEnAttente(parentId));
    }

    @GetMapping("/eleve/{eleveId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<List<FactureDTO>> getFacturesByEleve(@PathVariable Long eleveId) {
        return ResponseEntity.ok(factureService.getFacturesByEleve(eleveId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FactureDTO> createFacture(@RequestBody CreateFactureRequestDTO request) {
        return ResponseEntity.ok(factureService.createFacture(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> annulerFacture(@PathVariable Long id) {
        factureService.annulerFacture(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/verifier-expirations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> verifierFacturesExpirees() {
        factureService.verifierFacturesExpirees();
        return ResponseEntity.ok().build();
    }
}
