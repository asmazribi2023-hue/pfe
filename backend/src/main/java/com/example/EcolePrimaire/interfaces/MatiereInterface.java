package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.MatiereEntity;
import com.example.EcolePrimaire.entities.ParentEntity;

import java.util.List;

public interface MatiereInterface {

    MatiereEntity ajouterMatiere(MatiereEntity matiere);

    List<MatiereEntity> getAllMatieres();

    MatiereEntity getMatiereById(Long id);

    void supprimerMatiere(Long id);

    MatiereEntity modifierMatiere(Long id, MatiereEntity matiere);

}