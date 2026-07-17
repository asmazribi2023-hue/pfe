package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
@Table(name = "absence", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"eleve_id", "date", "seance"})
})
public class AbsenceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate date;
    private String motif;
    private String seance;
    @Column(nullable = false)
    private Boolean justifiee = false;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "eleve_id")
    private EleveEntity eleve;
}
