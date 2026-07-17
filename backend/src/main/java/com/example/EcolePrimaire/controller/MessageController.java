package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.BroadcastMessageRequest;
import com.example.EcolePrimaire.DTO.MessageDTO;
import com.example.EcolePrimaire.DTO.SendMessageRequest;
import com.example.EcolePrimaire.services.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/inbox")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<MessageDTO>> getInbox(Authentication auth) {
        return ResponseEntity.ok(messageService.getInbox(auth));
    }

    @GetMapping("/sent")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<MessageDTO>> getSent(Authentication auth) {
        return ResponseEntity.ok(messageService.getSent(auth));
    }

    @GetMapping("/thread/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<List<MessageDTO>> getThread(@PathVariable Long userId, Authentication auth) {
        return ResponseEntity.ok(messageService.getThread(userId, auth));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<MessageDTO> send(@Valid @RequestBody SendMessageRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.send(req, auth));
    }

    @PostMapping("/broadcast")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
    public ResponseEntity<Map<String, Integer>> broadcast(@Valid @RequestBody BroadcastMessageRequest req,
                                                           Authentication auth) {
        int sentCount = messageService.broadcast(req.getClasseId(), req.getContenu(), auth);
        return ResponseEntity.ok(Map.of("sentCount", sentCount));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<MessageDTO> markRead(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(messageService.markRead(id, auth));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        messageService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/conversation/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT','PARENT')")
    public ResponseEntity<Void> deleteConversation(@PathVariable Long userId, Authentication auth) {
        messageService.deleteConversation(userId, auth);
        return ResponseEntity.noContent().build();
    }
}
