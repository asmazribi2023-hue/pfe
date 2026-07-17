package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.EleveEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EleveRepository extends JpaRepository<EleveEntity, Long> {

    List<EleveEntity> findByParentsContaining(ParentEntity parent);

    List<EleveEntity> findByClasse_Id(Long classeId);
}
