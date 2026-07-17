package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.interfaces.UserInterface;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService implements UserInterface {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserEntity ajouterUser(UserEntity user) {
        user.setMotDePasse(passwordEncoder.encode(user.getMotDePasse()));
        return userRepository.save(user);
    }

    @Override
    public List<UserEntity> ajouterListeUsers(List<UserEntity> users) {
        users.forEach(u -> u.setMotDePasse(passwordEncoder.encode(u.getMotDePasse())));
        return userRepository.saveAll(users);
    }

    @Override
    public List<UserEntity> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public UserEntity getUserById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    @Override
    public void supprimerUser(Long id) {
        userRepository.deleteById(id);
    }

    @Override
    public UserEntity modifierUser(UserEntity user, Long id) {
        UserEntity existingUser = userRepository.findById(id).orElse(null);
        if (existingUser != null) {
            existingUser.setNom(user.getNom());
            existingUser.setPrenom(user.getPrenom());
            existingUser.setEmail(user.getEmail());
            if (user.getMotDePasse() != null && !user.getMotDePasse().isEmpty()) {
                existingUser.setMotDePasse(passwordEncoder.encode(user.getMotDePasse()));
            }
            existingUser.setTelephone(user.getTelephone());
            return userRepository.save(existingUser);
        }
        return null;
    }

    @Override
    public UserEntity getUserByNom(String nom) {
        return userRepository.findByNom(nom).orElse(null);
    }

    @Override
    public List<UserEntity> getUserByEmail(String email) {
        return userRepository.findByEmailContaining(email);
    }

    @Override
    public List<UserEntity> getUsersByRole(String role) {
        return userRepository.findByRole(role);
    }
}
