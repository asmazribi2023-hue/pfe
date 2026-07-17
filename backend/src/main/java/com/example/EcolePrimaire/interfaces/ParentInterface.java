package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.EleveEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import java.util.List;

public interface ParentInterface {

    ParentEntity modifierParent(ParentEntity parent, Long id);

    List<EleveEntity> getEnfantsByParentId(Long parentId);

    List<ParentEntity> getAllParents();

    void affecterEleveAParent(Long parentId, Long eleveId);
}