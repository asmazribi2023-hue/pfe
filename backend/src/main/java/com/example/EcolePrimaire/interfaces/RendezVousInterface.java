package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.RendezVousEntity;
import java.util.List;

public interface RendezVousInterface {
    RendezVousEntity ajouterRendezVous(RendezVousEntity rv);
    List<RendezVousEntity> getAllRendezVous();
    RendezVousEntity getRendezVousById(Long id);
    RendezVousEntity modifierStatut(Long id, String statut);
    List<RendezVousEntity> getRendezVousByParent(Long parentId);
    List<RendezVousEntity> getRendezVousByEnseignant(Long enseignantId);
    void supprimerRendezVous(Long id);
}
