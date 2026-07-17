package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.EleveEntity;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface EleveInterface {
    EleveEntity ajouterEleve(EleveEntity eleve);
    List<EleveEntity> getAllEleves();
    EleveEntity getEleveById(Long id);
    void supprimerEleve(Long id);
    EleveEntity modifierEleve(EleveEntity eleve, Long id);
    void importEleves(MultipartFile file) throws Exception;
}