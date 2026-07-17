package com.example.EcolePrimaire.repositories;

import com.example.EcolePrimaire.entities.FactureEntity;
import com.example.EcolePrimaire.entities.StatutFacture;
import com.example.EcolePrimaire.entities.TypeFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface FactureRepository extends JpaRepository<FactureEntity, Long> {
    List<FactureEntity> findByParentId(Long parentId);
    List<FactureEntity> findByEleveId(Long eleveId);
    List<FactureEntity> findByStatut(StatutFacture statut);
    List<FactureEntity> findByType(TypeFacture type);
    List<FactureEntity> findByParentIdAndStatut(Long parentId, StatutFacture statut);
    List<FactureEntity> findByDateEcheanceBefore(LocalDate date);
    List<FactureEntity> findByRecurrentTrue();
    FactureEntity findByNumeroFacture(String numeroFacture);
}
