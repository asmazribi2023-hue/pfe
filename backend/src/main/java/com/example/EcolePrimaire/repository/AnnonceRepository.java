package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.AnnonceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnonceRepository extends JpaRepository<AnnonceEntity, Long> {
    List<AnnonceEntity> findAllByOrderByDateDesc();
    boolean existsByClasse_Id(Long classeId);
}
