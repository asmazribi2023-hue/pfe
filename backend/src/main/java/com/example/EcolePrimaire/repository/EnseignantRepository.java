package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.EnseignantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EnseignantRepository extends JpaRepository<EnseignantEntity, Long> {
}