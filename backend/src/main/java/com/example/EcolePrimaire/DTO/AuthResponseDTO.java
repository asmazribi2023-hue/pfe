package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.UserEntity;
import lombok.Data;

@Data
public class AuthResponseDTO {
    private String accessToken;
    private String tokenType = "Bearer";
    private String email;
    private String role;
    private Long id;

    public AuthResponseDTO(String accessToken, UserEntity user) {
        this.accessToken = accessToken;
        this.id = user.getId();
        this.email = user.getEmail();
        this.role = user.getRole();
    }
}
