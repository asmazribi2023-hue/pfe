package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.EnseignantRequest;
import com.example.EcolePrimaire.DTO.ParentRequest;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.repository.EnseignantRepository;
import com.example.EcolePrimaire.repository.ParentRepository;
import com.example.EcolePrimaire.services.EnseignantService;
import com.example.EcolePrimaire.services.ParentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private ParentRepository parentRepository;

    @Autowired
    private EnseignantService enseignantService;

    @Autowired
    private ParentService parentService;

    @GetMapping("/enseignants")
    public List<EnseignantEntity> getEnseignants() {
        return enseignantRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @PostMapping("/enseignants/add")
    public EnseignantEntity addEnseignant(@RequestBody EnseignantEntity enseignant) {
        EnseignantRequest req = new EnseignantRequest();
        req.setNom(enseignant.getNom());
        req.setPrenom(enseignant.getPrenom());
        req.setEmail(enseignant.getEmail());
        req.setTelephone(enseignant.getTelephone());
        req.setSpecialite(enseignant.getSpecialite());
        req.setMatricule(enseignant.getMatricule());
        // grade supprimé
        req.setMotDePasse((enseignant.getMotDePasse() == null || enseignant.getMotDePasse().isBlank())
            ? "password123"
            : enseignant.getMotDePasse());
        Long id = enseignantService.create(req).getId();
        return enseignantRepository.findById(id).orElseThrow();
    }

    @PutMapping("/enseignants/update/{id}")
    public ResponseEntity<EnseignantEntity> updateEnseignant(
            @PathVariable Long id,
            @RequestBody EnseignantEntity enseignant) {
        return enseignantRepository.findById(id).map(exist -> {
            EnseignantRequest req = new EnseignantRequest();
            req.setNom(enseignant.getNom());
            req.setPrenom(enseignant.getPrenom());
            req.setEmail(enseignant.getEmail());
            req.setTelephone(enseignant.getTelephone());
            req.setSpecialite(enseignant.getSpecialite());
            req.setMatricule(enseignant.getMatricule());
            // grade supprimé
            req.setMotDePasse(enseignant.getMotDePasse());
            enseignantService.update(id, req);
            return ResponseEntity.ok(enseignantRepository.findById(id).orElseThrow());
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/enseignants/delete/{id}")
    public ResponseEntity<Void> deleteEnseignant(@PathVariable Long id) {
        enseignantService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/parents")
    public List<ParentEntity> getParents() {
        return parentRepository.findAll();
    }

    @PostMapping("/parents/add")
    public ParentEntity addParent(@RequestBody ParentEntity parent) {
        ParentRequest req = new ParentRequest();
        req.setNom(parent.getNom());
        req.setPrenom(parent.getPrenom());
        req.setEmail(parent.getEmail());
        req.setTelephone(parent.getTelephone());
        req.setMotDePasse((parent.getMotDePasse() == null || parent.getMotDePasse().isBlank())
            ? "password123"
            : parent.getMotDePasse());
        Long id = parentService.create(req).getId();
        return parentRepository.findById(id).orElseThrow();
    }

    @PutMapping("/parents/update/{id}")
    public ResponseEntity<ParentEntity> updateParent(
            @PathVariable Long id,
            @RequestBody ParentEntity parent) {
        return parentRepository.findById(id).map(exist -> {
            ParentRequest req = new ParentRequest();
            req.setNom(parent.getNom());
            req.setPrenom(parent.getPrenom());
            req.setEmail(parent.getEmail());
            req.setTelephone(parent.getTelephone());
            req.setMotDePasse(parent.getMotDePasse());
            parentService.update(id, req);
            return ResponseEntity.ok(parentRepository.findById(id).orElseThrow());
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/parents/delete/{id}")
    public ResponseEntity<Void> deleteParent(@PathVariable Long id) {
        parentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
