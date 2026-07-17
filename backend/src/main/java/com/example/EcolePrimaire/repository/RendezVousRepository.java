package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.RendezVousEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface RendezVousRepository extends JpaRepository<RendezVousEntity, Long> {
    List<RendezVousEntity> findByParentIdOrderByDateDescHeureDesc(Long parentId);
    List<RendezVousEntity> findByEnseignantIdOrderByDateDescHeureDesc(Long enseignantId);
    List<RendezVousEntity> findAllByOrderByDateDescHeureDesc();
    boolean existsByEnseignantIdAndDateAndHeureAndStatutIn(Long enseignantId,
                                                           LocalDate date,
                                                           String heure,
                                                           Collection<String> statuts);
    boolean existsByParentIdAndDateAndHeureAndStatutIn(Long parentId,
                                                       LocalDate date,
                                                       String heure,
                                                       Collection<String> statuts);
    boolean existsByEnseignantIdAndDateAndHeureAndStatutAndIdNot(Long enseignantId,
                                                                 LocalDate date,
                                                                 String heure,
                                                                 String statut,
                                                                 Long id);
}
