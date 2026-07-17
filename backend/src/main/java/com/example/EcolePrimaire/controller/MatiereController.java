package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.MatiereDTO;
import com.example.EcolePrimaire.services.MatiereService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/matieres")
public class MatiereController {

    private final MatiereService matiereService;

    public MatiereController(MatiereService matiereService) {
        this.matiereService = matiereService;
    }

    @GetMapping
    public ResponseEntity<List<MatiereDTO>> getAll(Authentication auth) {
        return ResponseEntity.ok(matiereService.findAll(auth));
    }

    @GetMapping("/my-matiere")
    @PreAuthorize("hasRole('ENSEIGNANT')")
    public ResponseEntity<List<MatiereDTO>> getMyMatiere(Authentication auth) {
        return ResponseEntity.ok(matiereService.findByEnseignant(auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MatiereDTO> create(@Valid @RequestBody MatiereDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matiereService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MatiereDTO> update(@PathVariable Long id,
                                              @Valid @RequestBody MatiereDTO req) {
        return ResponseEntity.ok(matiereService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        matiereService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
