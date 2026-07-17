package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.MatiereDTO;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.entities.MatiereEntity;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.DevoirRepository;
import com.example.EcolePrimaire.repository.EmploiDeTempsRepository;
import com.example.EcolePrimaire.repository.MatiereRepository;
import com.example.EcolePrimaire.repository.NoteRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MatiereService {

    private final MatiereRepository matiereRepository;
    private final NoteRepository noteRepository;
    private final DevoirRepository devoirRepository;
    private final EmploiDeTempsRepository emploiDeTempsRepository;
    private final UserRepository userRepository;

    public MatiereService(MatiereRepository matiereRepository,
                          NoteRepository noteRepository,
                          DevoirRepository devoirRepository,
                          EmploiDeTempsRepository emploiDeTempsRepository,
                          UserRepository userRepository) {
        this.matiereRepository = matiereRepository;
        this.noteRepository = noteRepository;
        this.devoirRepository = devoirRepository;
        this.emploiDeTempsRepository = emploiDeTempsRepository;
        this.userRepository = userRepository;
    }

    public List<MatiereDTO> findAll(Authentication auth) {
        // Si c'est un enseignant, retourner seulement sa matière
        if (auth != null) {
            String email = auth.getName();
            UserEntity user = userRepository.findByEmail(email).orElse(null);
            
            if (user instanceof EnseignantEntity) {
                return findByEnseignant(auth);
            }
        }
        
        // Sinon (admin, parent), retourner toutes les matières
        return matiereRepository.findAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<MatiereDTO> findByEnseignant(Authentication auth) {
        if (auth == null) {
            return new ArrayList<>();
        }
        
        String email = auth.getName();
        UserEntity user = userRepository.findByEmail(email).orElse(null);
        
        if (!(user instanceof EnseignantEntity)) {
            return new ArrayList<>();
        }
        
        EnseignantEntity enseignant = (EnseignantEntity) user;
        String specialite = enseignant.getSpecialite();
        
        if (specialite == null || specialite.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Chercher la matière par nom (specialite correspond au nom de la matière)
        return matiereRepository.findAll().stream()
                .filter(m -> specialite.equalsIgnoreCase(m.getNom()))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public MatiereDTO create(MatiereDTO req) {
        MatiereEntity m = new MatiereEntity();
        m.setNom(req.getNom());
        return toDTO(matiereRepository.save(m));
    }

    public MatiereDTO update(Long id, MatiereDTO req) {
        MatiereEntity m = matiereRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée: " + id));
        m.setNom(req.getNom());
        return toDTO(matiereRepository.save(m));
    }

    public void delete(Long id) {
        if (!matiereRepository.existsById(id)) {
            throw new ResourceNotFoundException("Matière non trouvée: " + id);
        }
        if (noteRepository.existsByMatiereId(id)
                || devoirRepository.existsByMatiereId(id)
                || emploiDeTempsRepository.existsByMatiereId(id)) {
            throw new ConflictException("Cette matière est utilisée et ne peut pas être supprimée");
        }
        matiereRepository.deleteById(id);
    }

    // Legacy method used by old code
    public MatiereEntity getMatiereById(Long id) {
        return matiereRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Matière non trouvée: " + id));
    }

    private MatiereDTO toDTO(MatiereEntity m) {
        MatiereDTO dto = new MatiereDTO();
        dto.setId(m.getId());
        dto.setNom(m.getNom());
        return dto;
    }
}
