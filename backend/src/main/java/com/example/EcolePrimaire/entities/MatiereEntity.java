package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name = "matiere")
public class MatiereEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    private String niveau;
}
