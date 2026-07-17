package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.DevoirEntity;
import java.util.List;

public interface DevoirInterface {

    DevoirEntity ajouterDevoir(DevoirEntity devoir);

    List<DevoirEntity> getAllDevoirs();

    DevoirEntity getDevoirById(Long id);

    void supprimerDevoir(Long id);

}