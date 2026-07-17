package com.example.EcolePrimaire.DTO;

import com.example.EcolePrimaire.entities.Role;
import com.example.EcolePrimaire.entities.UserEntity;

public class UserWithRoleRequest {

    private UserEntity user;
    private Role role;

    public UserEntity getUser() {
        return user;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}