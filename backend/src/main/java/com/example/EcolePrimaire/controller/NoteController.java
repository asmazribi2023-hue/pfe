package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.NoteDTO;
import com.example.EcolePrimaire.DTO.NoteRequest;
import com.example.EcolePrimaire.services.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<NoteDTO>> getAll(
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) Long matiereId,
            @RequestParam(required = false) Long eleveId,
            Authentication auth) {
        return ResponseEntity.ok(noteService.findAll(classeId, matiereId, eleveId, auth));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<NoteDTO> create(@Valid @RequestBody NoteRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(noteService.create(req, auth));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<NoteDTO> update(@PathVariable Long id,
                                           @Valid @RequestBody NoteRequest req,
                                           Authentication auth) {
        return ResponseEntity.ok(noteService.update(id, req, auth));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        noteService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/moyenne/{eleveId}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<Map<String, Object>> getMoyenne(@PathVariable Long eleveId,
                                                           Authentication auth) {
        return ResponseEntity.ok(noteService.getMoyenne(eleveId, auth));
    }

    @GetMapping("/bulletin/{eleveId}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<byte[]> getBulletin(@PathVariable Long eleveId, Authentication auth) {
        try {
            byte[] pdf = noteService.generateBulletin(eleveId, auth);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "bulletin_" + eleveId + ".pdf");
            return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
