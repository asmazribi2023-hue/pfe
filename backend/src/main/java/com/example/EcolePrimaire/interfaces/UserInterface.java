package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.UserEntity;
import java.util.List;

public interface UserInterface {

    UserEntity ajouterUser(UserEntity user);

    List<UserEntity> ajouterListeUsers(List<UserEntity> users);

    List<UserEntity> getAllUsers();

    UserEntity getUserById(Long id);

    void supprimerUser(Long id);

    UserEntity modifierUser(UserEntity user, Long id);

    UserEntity getUserByNom(String nom);

    List<UserEntity> getUserByEmail(String email);

    List<UserEntity> getUsersByRole(String role);
}
