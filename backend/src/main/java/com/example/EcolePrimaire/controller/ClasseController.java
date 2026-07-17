package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.ClasseDTO;
import com.example.EcolePrimaire.DTO.ClasseDetailDTO;
import com.example.EcolePrimaire.services.ClasseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/classes")
public class ClasseController {

    private final ClasseService classeService;

    public ClasseController(ClasseService classeService) {
        this.classeService = classeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<ClasseDTO>> getAll(Authentication auth) {
        return ResponseEntity.ok(classeService.findAll(auth));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<ClasseDetailDTO> getById(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(classeService.findById(id, auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClasseDTO> create(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classeService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClasseDTO> update(@PathVariable Long id,
                                             @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(classeService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        classeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/enseignant")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClasseDTO> assignTeacher(@PathVariable Long id,
                                                    @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(classeService.assignTeacher(id, body.get("enseignantId")));
    }

    @DeleteMapping("/{id}/enseignant/{enseignantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClasseDTO> removeTeacher(@PathVariable Long id,
                                                    @PathVariable Long enseignantId) {
        return ResponseEntity.ok(classeService.removeTeacher(id, enseignantId));
    }

    @PostMapping("/{id}/eleves")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClasseDetailDTO> bulkAddStudents(@PathVariable Long id,
                                                            @RequestBody Map<String, List<Long>> body) {
        return ResponseEntity.ok(classeService.bulkAddStudents(id, body.get("eleveIds")));
    }

    @DeleteMapping("/{id}/eleves/{eleveId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeStudent(@PathVariable Long id,
                                               @PathVariable Long eleveId) {
        classeService.removeStudent(id, eleveId);
        return ResponseEntity.noContent().build();
    }
}
