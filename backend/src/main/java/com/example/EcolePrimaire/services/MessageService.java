package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.MessageDTO;
import com.example.EcolePrimaire.DTO.SendMessageRequest;
import com.example.EcolePrimaire.entities.*;
import com.example.EcolePrimaire.exception.ResourceNotFoundException;
import com.example.EcolePrimaire.repository.ClasseRepository;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.MessageRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ClasseRepository classeRepository;
    private final EleveRepository eleveRepository;

    public MessageService(MessageRepository messageRepository,
                          UserRepository userRepository,
                          ClasseRepository classeRepository,
                          EleveRepository eleveRepository) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.classeRepository = classeRepository;
        this.eleveRepository = eleveRepository;
    }

    @Transactional(readOnly = true)
    public List<MessageDTO> getInbox(Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        return messageRepository.findByDestinataire_IdOrderByDateDesc(me.getId())
            .stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MessageDTO> getSent(Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        return messageRepository.findByExpediteur_IdOrderByDateDesc(me.getId())
            .stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MessageDTO> getThread(Long otherUserId, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        UserEntity other = userRepository.findById(otherUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable: " + otherUserId));
        validateThreadAccess(me, other);
        return messageRepository.findThread(me.getId(), otherUserId).stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional
    public MessageDTO send(SendMessageRequest req, Authentication auth) {
        UserEntity expediteur = getCurrentUser(auth);
        UserEntity destinataire = userRepository.findById(req.getDestinataireId())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable: " + req.getDestinataireId()));

        validateCrossRole(expediteur, destinataire);
        if (expediteur.getId().equals(destinataire.getId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Vous ne pouvez pas vous envoyer un message");
        }

        MessageEntity message = new MessageEntity();
        message.setExpediteur(expediteur);
        message.setDestinataire(destinataire);
        message.setContenu(req.getContenu());
        message.setDate(LocalDateTime.now());
        message.setRead(false);
        return toDTO(messageRepository.save(message));
    }

    @Transactional
    public int broadcast(Long classeId, String contenu, Authentication auth) {
        UserEntity sender = getCurrentUser(auth);
        String role = normalizeRole(sender.getRole());
        if (!"ADMIN".equals(role) && !"ENSEIGNANT".equals(role)) {
            throw new AccessDeniedException("Seuls un admin ou un enseignant peuvent diffuser un message");
        }

        ClasseEntity classe = classeRepository.findById(classeId)
            .orElseThrow(() -> new ResourceNotFoundException("Classe introuvable: " + classeId));
        if ("ENSEIGNANT".equals(role)) {
            if (!classe.hasEnseignant(sender.getId())) {
                throw new AccessDeniedException("Vous n'êtes pas affecté à cette classe");
            }
        }

        Set<ParentEntity> parents = eleveRepository.findByClasse_Id(classeId).stream()
            .flatMap(e -> e.getParents().stream())
            .collect(Collectors.toSet());

        int sent = 0;
        for (ParentEntity parent : parents) {
            MessageEntity message = new MessageEntity();
            message.setExpediteur(sender);
            message.setDestinataire(parent);
            message.setContenu(contenu);
            message.setDate(LocalDateTime.now());
            message.setRead(false);
            messageRepository.save(message);
            sent++;
        }
        return sent;
    }

    @Transactional
    public MessageDTO markRead(Long messageId, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        MessageEntity message = messageRepository.findById(messageId)
            .orElseThrow(() -> new ResourceNotFoundException("Message introuvable: " + messageId));
        if (message.getDestinataire() == null || !message.getDestinataire().getId().equals(me.getId())) {
            throw new AccessDeniedException("Vous ne pouvez pas marquer ce message comme lu");
        }
        message.setRead(true);
        return toDTO(messageRepository.save(message));
    }

    @Transactional
    public void delete(Long messageId, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        MessageEntity message = messageRepository.findById(messageId)
            .orElseThrow(() -> new ResourceNotFoundException("Message introuvable: " + messageId));
        // Seul l'expéditeur ou le destinataire peut supprimer
        boolean isParticipant =
            (message.getExpediteur() != null && message.getExpediteur().getId().equals(me.getId())) ||
            (message.getDestinataire() != null && message.getDestinataire().getId().equals(me.getId()));
        if (!isParticipant) {
            throw new AccessDeniedException("Vous ne pouvez pas supprimer ce message");
        }
        messageRepository.delete(message);
    }

    @Transactional
    public void deleteConversation(Long otherUserId, Authentication auth) {
        UserEntity me = getCurrentUser(auth);
        List<MessageEntity> thread = messageRepository.findThread(me.getId(), otherUserId);
        messageRepository.deleteAll(thread);
    }

    private UserEntity getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
    }

    private void validateCrossRole(UserEntity expediteur, UserEntity destinataire) {
        String senderRole = normalizeRole(expediteur.getRole());
        String receiverRole = normalizeRole(destinataire.getRole());
        boolean parentTeacherPair =
            ("PARENT".equals(senderRole) && "ENSEIGNANT".equals(receiverRole))
                || ("ENSEIGNANT".equals(senderRole) && "PARENT".equals(receiverRole));
        boolean parentAdminPair =
            ("PARENT".equals(senderRole) && "ADMIN".equals(receiverRole))
                || ("ADMIN".equals(senderRole) && "PARENT".equals(receiverRole));
        boolean adminTeacherPair =
            ("ADMIN".equals(senderRole) && "ENSEIGNANT".equals(receiverRole))
                || ("ENSEIGNANT".equals(senderRole) && "ADMIN".equals(receiverRole));
        boolean allowed = parentTeacherPair || parentAdminPair || adminTeacherPair;
        if (!allowed) {
            throw new AccessDeniedException("Destinataire non autorisé pour votre rôle");
        }

        if ("PARENT".equals(senderRole) && "ENSEIGNANT".equals(receiverRole)) {
            ensureParentTeacherLink((ParentEntity) expediteur, (EnseignantEntity) destinataire);
            return;
        }

        if ("ENSEIGNANT".equals(senderRole) && "PARENT".equals(receiverRole)) {
            ensureParentTeacherLink((ParentEntity) destinataire, (EnseignantEntity) expediteur);
        }
    }

    private void validateThreadAccess(UserEntity me, UserEntity other) {
        String myRole = normalizeRole(me.getRole());
        String otherRole = normalizeRole(other.getRole());

        boolean parentTeacherPair =
            ("PARENT".equals(myRole) && "ENSEIGNANT".equals(otherRole))
                || ("ENSEIGNANT".equals(myRole) && "PARENT".equals(otherRole));
        boolean parentAdminPair =
            ("ADMIN".equals(myRole) && "PARENT".equals(otherRole))
                || ("PARENT".equals(myRole) && "ADMIN".equals(otherRole));
        boolean adminTeacherPair =
            ("ADMIN".equals(myRole) && "ENSEIGNANT".equals(otherRole))
                || ("ENSEIGNANT".equals(myRole) && "ADMIN".equals(otherRole));
        boolean allowed = parentTeacherPair || parentAdminPair || adminTeacherPair;

        if (!allowed) {
            throw new AccessDeniedException("Conversation non autorisée pour votre rôle");
        }

        if ("PARENT".equals(myRole) && "ENSEIGNANT".equals(otherRole)) {
            ensureParentTeacherLink((ParentEntity) me, (EnseignantEntity) other);
        } else if ("ENSEIGNANT".equals(myRole) && "PARENT".equals(otherRole)) {
            ensureParentTeacherLink((ParentEntity) other, (EnseignantEntity) me);
        }
    }

    private void ensureParentTeacherLink(ParentEntity parent, EnseignantEntity enseignant) {
        boolean linked = eleveRepository.findByParentsContaining(parent).stream()
            .anyMatch(e -> e.getClasse() != null
                && e.getClasse().hasEnseignant(enseignant.getId()));
        if (!linked) {
            throw new AccessDeniedException("Ce parent et cet enseignant ne sont pas liés par une classe");
        }
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return "";
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            return normalized.substring("ROLE_".length());
        }
        return normalized;
    }

    private MessageDTO toDTO(MessageEntity m) {
        MessageDTO dto = new MessageDTO();
        dto.setId(m.getId());
        dto.setContenu(m.getContenu());
        dto.setDate(m.getDate());
        dto.setRead(m.isRead());
        if (m.getExpediteur() != null) {
            dto.setExpediteur(toUserInfo(m.getExpediteur()));
        }
        if (m.getDestinataire() != null) {
            dto.setDestinataire(toUserInfo(m.getDestinataire()));
        }
        return dto;
    }

    private MessageDTO.UserInfo toUserInfo(UserEntity user) {
        MessageDTO.UserInfo info = new MessageDTO.UserInfo();
        info.setId(user.getId());
        info.setNom(user.getNom());
        info.setPrenom(user.getPrenom());
        info.setRole(user.getRole());
        return info;
    }
}
