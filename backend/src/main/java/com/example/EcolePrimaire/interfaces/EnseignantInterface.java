package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.EnseignantEntity;
import java.util.List;

public interface EnseignantInterface {

    EnseignantEntity modifierEnseignant(Long id, EnseignantEntity e);      // ✅// ✅
}