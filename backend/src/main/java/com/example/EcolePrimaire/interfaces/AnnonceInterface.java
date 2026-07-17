package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.AnnonceEntity;
import java.util.List;

public interface AnnonceInterface {
    AnnonceEntity ajouterAnnonce(AnnonceEntity annonce);
    List<AnnonceEntity> getAllAnnonces();
    AnnonceEntity getAnnonceById(Long id);
    AnnonceEntity modifierAnnonce(AnnonceEntity annonce, Long id);
    void supprimerAnnonce(Long id);
    List<AnnonceEntity> getAnnoncesByAudience(String audience);
    List<AnnonceEntity> getAnnoncesByClasse(Long classeId);
}
