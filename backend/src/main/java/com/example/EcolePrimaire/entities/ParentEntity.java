package com.example.EcolePrimaire.entities;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@Table(name = "parent")
@DiscriminatorValue("PARENT")
public class ParentEntity extends UserEntity {
}
