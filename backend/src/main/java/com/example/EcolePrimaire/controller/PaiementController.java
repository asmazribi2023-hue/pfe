package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.PaiementRequestDTO;
import com.example.EcolePrimaire.DTO.TransactionDTO;
import com.example.EcolePrimaire.services.PaiementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/paiements")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PaiementController {

    private final PaiementService paiementService;

    @PostMapping("/effectuer")
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    public ResponseEntity<TransactionDTO> effectuerPaiement(@RequestBody PaiementRequestDTO request) {
        try {
            TransactionDTO transaction = paiementService.effectuerPaiement(request);
            return ResponseEntity.ok(transaction);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
