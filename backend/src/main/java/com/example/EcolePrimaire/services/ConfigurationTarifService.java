package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.ConfigurationTarifDTO;
import com.example.EcolePrimaire.entities.ConfigurationTarifEntity;
import com.example.EcolePrimaire.entities.TypeFacture;
import com.example.EcolePrimaire.repositories.ConfigurationTarifRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConfigurationTarifService {

    private final ConfigurationTarifRepository configurationTarifRepository;

    @Transactional(readOnly = true)
    public List<ConfigurationTarifDTO> getAllConfigurations() {
        return configurationTarifRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConfigurationTarifDTO> getConfigurationsActives() {
        return configurationTarifRepository.findByActifTrue().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ConfigurationTarifDTO getConfigurationByType(TypeFacture type) {
        return configurationTarifRepository.findByType(type)
                .map(this::convertToDTO)
                .orElse(null);
    }

    @Transactional
    public ConfigurationTarifDTO createOrUpdateConfiguration(ConfigurationTarifDTO dto) {
        ConfigurationTarifEntity config;
        
        if (dto.getId() != null) {
            config = configurationTarifRepository.findById(dto.getId())
                    .orElse(new ConfigurationTarifEntity());
        } else {
            config = configurationTarifRepository.findByType(dto.getType())
                    .orElse(new ConfigurationTarifEntity());
        }

        config.setType(dto.getType());
        config.setMontantDefaut(dto.getMontantDefaut());
        config.setDescription(dto.getDescription());
        config.setActif(dto.isActif());
        config.setAnneeScolaire(dto.getAnneeScolaire());

        ConfigurationTarifEntity saved = configurationTarifRepository.save(config);
        return convertToDTO(saved);
    }

    @Transactional
    public void deleteConfiguration(Long id) {
        configurationTarifRepository.deleteById(id);
    }

    private ConfigurationTarifDTO convertToDTO(ConfigurationTarifEntity entity) {
        ConfigurationTarifDTO dto = new ConfigurationTarifDTO();
        dto.setId(entity.getId());
        dto.setType(entity.getType());
        dto.setMontantDefaut(entity.getMontantDefaut());
        dto.setDescription(entity.getDescription());
        dto.setActif(entity.isActif());
        dto.setAnneeScolaire(entity.getAnneeScolaire());
        return dto;
    }
}
