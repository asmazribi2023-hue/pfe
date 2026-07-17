package com.example.EcolePrimaire.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageDTO {
    private Long id;
    private String contenu;
    private LocalDateTime date;
    private boolean isRead;
    private UserInfo expediteur;
    private UserInfo destinataire;

    @Data
    public static class UserInfo {
        private Long id;
        private String nom;
        private String prenom;
        private String role;
    }
}
