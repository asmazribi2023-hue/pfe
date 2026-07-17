package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.AbsenceEntity;
import java.util.List;

public interface AbsenceInterface {
    AbsenceEntity ajouterAbsence(AbsenceEntity absence);
    AbsenceEntity modifierAbsence(Long id, AbsenceEntity absence);
    AbsenceEntity getAbsenceById(Long id);
    void supprimerAbsence(Long id);
    List<AbsenceEntity> getAllAbsences();
    List<AbsenceEntity> getAbsencesByEleve(Long eleveId);
}