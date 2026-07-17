package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.ConfigurationTarifDTO;
import com.example.EcolePrimaire.entities.TypeFacture;
import com.example.EcolePrimaire.services.ConfigurationTarifService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tarifs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ConfigurationTarifController {

    private final ConfigurationTarifService configurationTarifService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ConfigurationTarifDTO>> getAllConfigurations() {
        return ResponseEntity.ok(configurationTarifService.getAllConfigurations());
    }

    @GetMapping("/actifs")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<List<ConfigurationTarifDTO>> getConfigurationsActives() {
        return ResponseEntity.ok(configurationTarifService.getConfigurationsActives());
    }

    @GetMapping("/type/{type}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<ConfigurationTarifDTO> getConfigurationByType(@PathVariable TypeFacture type) {
        ConfigurationTarifDTO config = configurationTarifService.getConfigurationByType(type);
        if (config != null) {
            return ResponseEntity.ok(config);
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ConfigurationTarifDTO> createOrUpdateConfiguration(@RequestBody ConfigurationTarifDTO dto) {
        return ResponseEntity.ok(configurationTarifService.createOrUpdateConfiguration(dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteConfiguration(@PathVariable Long id) {
        configurationTarifService.deleteConfiguration(id);
        return ResponseEntity.ok().build();
    }
}
