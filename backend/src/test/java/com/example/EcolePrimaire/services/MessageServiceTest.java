package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.DTO.MessageDTO;
import com.example.EcolePrimaire.DTO.SendMessageRequest;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.entities.MessageEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.repository.ClasseRepository;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.MessageRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ClasseRepository classeRepository;
    @Mock
    private EleveRepository eleveRepository;

    private MessageService messageService;

    @BeforeEach
    void setUp() {
        messageService = new MessageService(messageRepository, userRepository, classeRepository, eleveRepository);
    }

    @Test
    void sendShouldAllowAdminToMessageTeacher() {
        UserEntity admin = new UserEntity();
        admin.setId(1L);
        admin.setEmail("admin@test.com");
        admin.setRole("ADMIN");

        EnseignantEntity teacher = new EnseignantEntity();
        teacher.setId(2L);
        teacher.setEmail("teacher@test.com");
        teacher.setRole("ENSEIGNANT");

        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        when(userRepository.findById(teacher.getId())).thenReturn(Optional.of(teacher));
        when(messageRepository.save(any(MessageEntity.class))).thenAnswer(invocation -> {
            MessageEntity message = invocation.getArgument(0);
            message.setId(100L);
            return message;
        });

        SendMessageRequest request = new SendMessageRequest();
        request.setDestinataireId(teacher.getId());
        request.setContenu("Bonjour");

        Authentication auth = new UsernamePasswordAuthenticationToken("admin@test.com", "x", List.of());
        MessageDTO result = messageService.send(request, auth);

        assertEquals(teacher.getId(), result.getDestinataire().getId());
        assertEquals(admin.getId(), result.getExpediteur().getId());
        verify(messageRepository).save(any(MessageEntity.class));
    }

    @Test
    void sendShouldRejectParentToUnlinkedTeacher() {
        ParentEntity parent = new ParentEntity();
        parent.setId(10L);
        parent.setEmail("parent@test.com");
        parent.setRole("PARENT");

        EnseignantEntity teacher = new EnseignantEntity();
        teacher.setId(20L);
        teacher.setEmail("teacher@test.com");
        teacher.setRole("ENSEIGNANT");

        when(userRepository.findByEmail("parent@test.com")).thenReturn(Optional.of(parent));
        when(userRepository.findById(teacher.getId())).thenReturn(Optional.of(teacher));
        when(eleveRepository.findByParentsContaining(parent)).thenReturn(List.of());

        SendMessageRequest request = new SendMessageRequest();
        request.setDestinataireId(teacher.getId());
        request.setContenu("Bonjour");

        Authentication auth = new UsernamePasswordAuthenticationToken("parent@test.com", "x", List.of());
        assertThrows(AccessDeniedException.class, () -> messageService.send(request, auth));
        verify(messageRepository, never()).save(any(MessageEntity.class));
    }
}
