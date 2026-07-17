package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.AnnonceDTO;
import com.example.EcolePrimaire.DTO.AnnonceRequest;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.AnnonceRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class AnnonceService {

    private final AnnonceRepository annonceRepository;
    private final UserRepository userRepository;

    public AnnonceService(AnnonceRepository annonceRepository,
                          UserRepository userRepository) {
        this.annonceRepository = annonceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AnnonceDTO> findAll(Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        List<AnnonceEntity> annonces = annonceRepository.findAllByOrderByDateDesc();

        if ("ADMIN".equals(role)) {
            return annonces.stream().map(this::toDTO).collect(Collectors.toList());
        }

        if ("ENSEIGNANT".equals(role)) {
            return annonces.stream()
                .filter(a -> "ENSEIGNANT".equals(a.getAudience()))
                .map(this::toDTO)
                .collect(Collectors.toList());
        }

        if ("PARENT".equals(role)) {
            return annonces.stream()
                .filter(a -> "PARENT".equals(a.getAudience()))
                .map(this::toDTO)
                .collect(Collectors.toList());
        }

        return List.of();
    }

    @Transactional
    public AnnonceDTO create(AnnonceRequest req, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException("Seul l'admin peut publier une annonce");
        }

        String audience = normalizeAudience(req.getAudience());

        AnnonceEntity annonce = new AnnonceEntity();
        annonce.setTitre(req.getTitre());
        annonce.setContenu(req.getContenu());
        annonce.setAudience(audience);
        annonce.setClasse(null);
        annonce.setAuteur(me);
        annonce.setDate(LocalDateTime.now());
        return toDTO(annonceRepository.save(annonce));
    }

    @Transactional
    public AnnonceDTO update(Long id, AnnonceRequest req, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException("Seul l'admin peut modifier une annonce");
        }
        AnnonceEntity annonce = annonceRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable: " + id));

        String audience = normalizeAudience(req.getAudience());

        annonce.setTitre(req.getTitre());
        annonce.setContenu(req.getContenu());
        annonce.setAudience(audience);
        annonce.setClasse(null);
        return toDTO(annonceRepository.save(annonce));
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        String role = normalizeRole(me.getRole());
        if (!"ADMIN".equals(role)) {
            throw new AccessDeniedException("Seul l'admin peut supprimer une annonce");
        }
        AnnonceEntity annonce = annonceRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Annonce introuvable: " + id));
        annonceRepository.delete(annonce);
    }

    private UserEntity getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private String normalizeAudience(String audience) {
        String normalized = audience == null ? "" : audience.trim().toUpperCase(Locale.ROOT);
        if (!"ENSEIGNANT".equals(normalized) && !"PARENT".equals(normalized)) {
            throw new ResponseStatusException(BAD_REQUEST, "Audience invalide (ENSEIGNANT/PARENT)");
        }
        return normalized;
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return "";
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            return normalized.substring("ROLE_".length());
        }
        return normalized;
    }

    private AnnonceDTO toDTO(AnnonceEntity a) {
        AnnonceDTO dto = new AnnonceDTO();
        dto.setId(a.getId());
        dto.setTitre(a.getTitre());
        dto.setContenu(a.getContenu());
        dto.setDate(a.getDate());
        dto.setAudience(a.getAudience());
        if (a.getClasse() != null) {
            AnnonceDTO.ClasseInfo classeInfo = new AnnonceDTO.ClasseInfo();
            classeInfo.setId(a.getClasse().getId());
            classeInfo.setNom(a.getClasse().getNom());
            dto.setClasse(classeInfo);
        }
        if (a.getAuteur() != null) {
            AnnonceDTO.AuteurInfo auteurInfo = new AnnonceDTO.AuteurInfo();
            auteurInfo.setId(a.getAuteur().getId());
            auteurInfo.setNom(a.getAuteur().getNom());
            auteurInfo.setPrenom(a.getAuteur().getPrenom());
            auteurInfo.setRole(a.getAuteur().getRole());
            dto.setAuteur(auteurInfo);
        }
        return dto;
    }
}
