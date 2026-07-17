package com.example.EcolePrimaire.repositories;

import com.example.EcolePrimaire.entities.ConfigurationTarifEntity;
import com.example.EcolePrimaire.entities.TypeFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConfigurationTarifRepository extends JpaRepository<ConfigurationTarifEntity, Long> {
    Optional<ConfigurationTarifEntity> findByType(TypeFacture type);
    List<ConfigurationTarifEntity> findByActifTrue();
    List<ConfigurationTarifEntity> findByAnneeScolaire(String anneeScolaire);
}
