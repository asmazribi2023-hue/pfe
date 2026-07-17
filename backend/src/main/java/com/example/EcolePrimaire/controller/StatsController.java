package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.entities.AbsenceEntity;
import com.example.EcolePrimaire.entities.NoteEntity;
import com.example.EcolePrimaire.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/stats")
public class StatsController {

    private final EleveRepository eleveRepository;
    private final EnseignantRepository enseignantRepository;
    private final ParentRepository parentRepository;
    private final ClasseRepository classeRepository;
    private final AbsenceRepository absenceRepository;
    private final NoteRepository noteRepository;

    public StatsController(EleveRepository eleveRepository,
                           EnseignantRepository enseignantRepository,
                           ParentRepository parentRepository,
                           ClasseRepository classeRepository,
                           AbsenceRepository absenceRepository,
                           NoteRepository noteRepository) {
        this.eleveRepository = eleveRepository;
        this.enseignantRepository = enseignantRepository;
        this.parentRepository = parentRepository;
        this.classeRepository = classeRepository;
        this.absenceRepository = absenceRepository;
        this.noteRepository = noteRepository;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Long>> getOverview() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("totalEleves", eleveRepository.count());
        stats.put("totalEnseignants", enseignantRepository.count());
        stats.put("totalParents", parentRepository.count());
        stats.put("totalClasses", classeRepository.count());
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/absences")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getAbsenceStats() {
        int year = LocalDate.now().getYear();
        List<AbsenceEntity> absences = absenceRepository.findAll().stream()
            .filter(a -> a.getDate() != null && a.getDate().getYear() == year)
            .collect(Collectors.toList());

        Map<String, Long> byClasseCount = absences.stream()
            .filter(a -> a.getEleve() != null && a.getEleve().getClasse() != null)
            .collect(Collectors.groupingBy(a -> a.getEleve().getClasse().getNom(), Collectors.counting()));

        List<Map<String, Object>> byClasse = byClasseCount.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .map(e -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("classe", e.getKey());
                item.put("count", e.getValue());
                return item;
            })
            .collect(Collectors.toList());

        Map<String, Long> topAbsentsCount = absences.stream()
            .filter(a -> a.getEleve() != null)
            .collect(Collectors.groupingBy(
                a -> a.getEleve().getNom() + " " + a.getEleve().getPrenom(),
                Collectors.counting()
            ));

        List<Map<String, Object>> topAbsents = topAbsentsCount.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .limit(10)
            .map(e -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("eleve", e.getKey());
                item.put("count", e.getValue());
                return item;
            })
            .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
            "byClasse", byClasse,
            "topAbsents", topAbsents
        ));
    }

    @GetMapping("/notes")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getNoteStats() {
        int year = LocalDate.now().getYear();
        List<NoteEntity> notes = noteRepository.findAll().stream()
            .filter(n -> n.getDate() != null && n.getDate().getYear() == year)
            .collect(Collectors.toList());

        Map<String, Double> classAverage = notes.stream()
            .filter(n -> n.getEleve() != null && n.getEleve().getClasse() != null && n.getValeur() != null)
            .collect(Collectors.groupingBy(
                n -> n.getEleve().getClasse().getNom(),
                Collectors.averagingDouble(NoteEntity::getValeur)
            ));

        List<Map<String, Object>> distribution = classAverage.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("classe", e.getKey());
                item.put("moyenne", Math.round(e.getValue() * 100.0) / 100.0);
                return item;
            })
            .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of("distributionByClasse", distribution));
    }
}
