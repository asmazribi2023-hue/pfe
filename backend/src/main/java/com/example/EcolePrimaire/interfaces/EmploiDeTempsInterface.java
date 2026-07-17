package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.DTO.EmploiTempsDTO;
import com.example.EcolePrimaire.entities.EmploiDeTempsEntity;
import java.util.List;

public interface EmploiDeTempsInterface {
    EmploiDeTempsEntity ajouterEmploi(EmploiDeTempsEntity emploi);
    List<EmploiDeTempsEntity> getAllEmplois();
    EmploiDeTempsEntity getEmploiById(Long id);
    EmploiDeTempsEntity modifierEmploi(Long id, EmploiDeTempsEntity emploi);
    void supprimerEmploi(Long id);
    void ajouterEmploiDTO(EmploiTempsDTO dto, Long classeId); // ✅
    EmploiTempsDTO getEmploiTemps(Long classeId);             // ✅
}