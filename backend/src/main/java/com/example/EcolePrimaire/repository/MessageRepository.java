package com.example.EcolePrimaire.repository;

import com.example.EcolePrimaire.entities.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<MessageEntity, Long> {

    List<MessageEntity> findByDestinataire_IdOrderByDateDesc(Long destinataireId);
    List<MessageEntity> findByExpediteur_IdOrderByDateDesc(Long expediteurId);

    @Query("""
        SELECT m FROM MessageEntity m
        WHERE (m.expediteur.id = :userId AND m.destinataire.id = :otherId)
           OR (m.expediteur.id = :otherId AND m.destinataire.id = :userId)
        ORDER BY m.date ASC
    """)
    List<MessageEntity> findThread(@Param("userId") Long userId, @Param("otherId") Long otherId);
}
