package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.AnnonceDTO;
import com.example.EcolePrimaire.DTO.AnnonceRequest;
import com.example.EcolePrimaire.services.AnnonceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/annonces")
public class AnnonceController {

    private final AnnonceService annonceService;

    public AnnonceController(AnnonceService annonceService) {
        this.annonceService = annonceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<AnnonceDTO>> getAll(Authentication auth) {
        return ResponseEntity.ok(annonceService.findAll(auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnonceDTO> create(@Valid @RequestBody AnnonceRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(annonceService.create(req, auth));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnonceDTO> update(@PathVariable Long id,
                                             @Valid @RequestBody AnnonceRequest req,
                                             Authentication auth) {
        return ResponseEntity.ok(annonceService.update(id, req, auth));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        annonceService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }
}
