package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.EleveDTO;
import com.example.EcolePrimaire.DTO.EleveDetailDTO;
import com.example.EcolePrimaire.DTO.ImportResultDTO;
import com.example.EcolePrimaire.services.EleveService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/eleves")
public class EleveController {

    private final EleveService eleveService;

    public EleveController(EleveService eleveService) {
        this.eleveService = eleveService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<EleveDTO>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long classeId,
            Authentication auth) {
        return ResponseEntity.ok(eleveService.findAll(search, classeId, auth));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<EleveDetailDTO> getById(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(eleveService.findById(id, auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EleveDTO> create(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eleveService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EleveDTO> update(@PathVariable Long id,
                                            @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(eleveService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eleveService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/classe")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EleveDTO> changeClasse(@PathVariable Long id,
                                                  @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(eleveService.changeClasse(id, body.get("classeId")));
    }

    @PostMapping("/{id}/parents")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EleveDTO> linkParents(@PathVariable Long id,
                                                 @RequestBody Map<String, List<Long>> body) {
        return ResponseEntity.ok(eleveService.linkParents(id, body.get("parentIds")));
    }

    @PostMapping("/import")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImportResultDTO> importEleves(@RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(eleveService.importEleves(file));
        } catch (Exception e) {
            ImportResultDTO err = new ImportResultDTO();
            err.setImported(0);
            err.setErrors(List.of(e.getMessage()));
            return ResponseEntity.badRequest().body(err);
        }
    }
}
