package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.DevoirEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// DevoirRepository.java
@Repository
public interface DevoirRepository extends JpaRepository<DevoirEntity, Long> {

    @EntityGraph(attributePaths = {"classe", "matiere", "enseignant"})
    List<DevoirEntity> findAll();

    @EntityGraph(attributePaths = {"classe", "matiere", "enseignant"})
    List<DevoirEntity> findByClasse_Id(Long classeId);

    @EntityGraph(attributePaths = {"classe", "matiere", "enseignant"})
    List<DevoirEntity> findByEnseignantId(Long enseignantId);

    boolean existsByMatiereId(Long matiereId);
}