package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.EmploiDeTempsEntity;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface EmploiDeTempsRepository extends JpaRepository<EmploiDeTempsEntity, Long> {

    List<EmploiDeTempsEntity> findByClasseId(Long classeId);

    List<EmploiDeTempsEntity> findByEnseignantId(Long enseignantId);

    boolean existsByMatiereId(Long matiereId);

    @Transactional
    void deleteByClasseId(Long classeId);
}