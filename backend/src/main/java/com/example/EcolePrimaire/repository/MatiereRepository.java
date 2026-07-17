package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.MatiereEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MatiereRepository extends JpaRepository<MatiereEntity, Long> {
    Optional<MatiereEntity> findByNom(String nom);
}
