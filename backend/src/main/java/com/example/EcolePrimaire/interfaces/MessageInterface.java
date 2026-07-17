package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.MessageEntity;
import java.util.List;

public interface MessageInterface {

    MessageEntity envoyerMessage(MessageEntity message);

    List<MessageEntity> getAllMessages();

    List<MessageEntity> getMessagesByDestinataire(Long destinataireId);

    void supprimerMessage(Long id);

    MessageEntity modifierMessage(Long id, MessageEntity message);
}
