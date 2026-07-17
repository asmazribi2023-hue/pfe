package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.ParentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ParentRepository extends JpaRepository<ParentEntity, Long> {

    Optional<ParentEntity> findByEmail(String email);
}
