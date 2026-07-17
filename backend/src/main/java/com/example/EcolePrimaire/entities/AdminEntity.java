package com.example.EcolePrimaire.entities;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "admin_entity")
@DiscriminatorValue("ADMIN")
public class AdminEntity extends UserEntity {

}