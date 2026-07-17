package com.example.EcolePrimaire.repositories;

import com.example.EcolePrimaire.entities.TravailDemandeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface TravailDemandeRepository extends JpaRepository<TravailDemandeEntity, Long> {
    List<TravailDemandeEntity> findByClasseId(Long classeId);
    List<TravailDemandeEntity> findByClasseIdAndDate(Long classeId, LocalDate date);
    List<TravailDemandeEntity> findByClasseIdAndDateBetween(Long classeId, LocalDate startDate, LocalDate endDate);
}
