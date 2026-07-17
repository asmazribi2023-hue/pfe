package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.AbsenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AbsenceRepository extends JpaRepository<AbsenceEntity, Long> {
    List<AbsenceEntity> findByEleveId(Long eleveId);
    List<AbsenceEntity> findByEleve_Classe_Id(Long classeId);
    List<AbsenceEntity> findByEleveIdAndDateBetween(Long eleveId, LocalDate start, LocalDate end);
    List<AbsenceEntity> findByEleve_Classe_IdAndDateBetween(Long classeId, LocalDate start, LocalDate end);
    List<AbsenceEntity> findByEleve_Classe_IdAndDateAndSeance(Long classeId, LocalDate date, String seance);
    Optional<AbsenceEntity> findByEleveIdAndDateAndSeance(Long eleveId, LocalDate date, String seance);
    long countByEleveId(Long eleveId);
}