package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.NoteEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoteRepository extends JpaRepository<NoteEntity, Long> {

    @Query("SELECT n FROM NoteEntity n LEFT JOIN FETCH n.matiere LEFT JOIN FETCH n.enseignant WHERE n.eleve.id = :eleveId")
    List<NoteEntity> findByEleveId(@Param("eleveId") Long eleveId);

    List<NoteEntity> findByEleveIdAndMatiereId(Long eleveId, Long matiereId);

    @Query("SELECT n FROM NoteEntity n LEFT JOIN FETCH n.matiere WHERE n.eleve.id = :eleveId ORDER BY n.date DESC")
    List<NoteEntity> findByEleveIdOrderByDateDesc(@Param("eleveId") Long eleveId, Pageable pageable);

    @Query("SELECT n FROM NoteEntity n LEFT JOIN FETCH n.matiere LEFT JOIN FETCH n.enseignant WHERE n.eleve.classe.id = :classeId")
    List<NoteEntity> findByEleve_Classe_Id(@Param("classeId") Long classeId);

    List<NoteEntity> findByEleve_Classe_IdAndMatiereId(Long classeId, Long matiereId);

    boolean existsByMatiereId(Long matiereId);

    @Query("SELECT AVG(n.valeur) FROM NoteEntity n")
    Double calculerMoyenne();
}