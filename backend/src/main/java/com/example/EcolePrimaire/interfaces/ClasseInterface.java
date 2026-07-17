package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.ClasseEntity;
import java.util.List;

public interface ClasseInterface {

    ClasseEntity ajouterClasse(ClasseEntity classe);

    List<ClasseEntity> getAllClasses();

    ClasseEntity getClasseById(Long id);

    void supprimerClasse(Long id);

    ClasseEntity modifierClasse(Long id, ClasseEntity classe);

    void affecterEleveAClasse(Long classeId, Long eleveId);

    void affecterEnseignantAClasse(Long classeId, Long enseignantId);
}