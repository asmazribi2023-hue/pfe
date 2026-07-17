package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.RendezVousDTO;
import com.example.EcolePrimaire.DTO.RendezVousRequest;
import com.example.EcolePrimaire.DTO.RendezVousStatusRequest;
import com.example.EcolePrimaire.services.RendezVousService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rendezvous")
public class RendezVousController {

    private final RendezVousService rendezVousService;

    public RendezVousController(RendezVousService rendezVousService) {
        this.rendezVousService = rendezVousService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<RendezVousDTO>> getAll(Authentication auth) {
        return ResponseEntity.ok(rendezVousService.findAll(auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('PARENT')")
    public ResponseEntity<RendezVousDTO> create(@Valid @RequestBody RendezVousRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rendezVousService.create(req, auth));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<RendezVousDTO> updateStatus(@PathVariable Long id,
                                                      @Valid @RequestBody RendezVousStatusRequest req,
                                                      Authentication auth) {
        return ResponseEntity.ok(rendezVousService.updateStatus(id, req.getStatut(), auth));
    }

    @PatchMapping("/{id}/reschedule")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<RendezVousDTO> reschedule(@PathVariable Long id,
                                                    @RequestBody java.util.Map<String, String> body,
                                                    Authentication auth) {
        return ResponseEntity.ok(rendezVousService.reschedule(id, body.get("date"), body.get("heure"), auth));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        rendezVousService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }
}
