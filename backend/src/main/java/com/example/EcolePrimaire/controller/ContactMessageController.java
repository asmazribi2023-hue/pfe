package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.entities.ContactMessageEntity;
import com.example.EcolePrimaire.repository.ContactMessageRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/contact-messages")
public class ContactMessageController {

    private final ContactMessageRepository repo;

    public ContactMessageController(ContactMessageRepository repo) {
        this.repo = repo;
    }
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ContactMessageEntity>> getAll() {
        return ResponseEntity.ok(repo.findAllByOrderByDateEnvoiDesc());
    }
    @GetMapping("/unread-count")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        return ResponseEntity.ok(Map.of("count", repo.countByLuFalse()));
    }

    // ─── Marquer un message comme lu ─────────────────────────────────────────
    @PatchMapping("/{id}/read")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContactMessageEntity> markRead(@PathVariable Long id) {
        return repo.findById(id).map(msg -> {
            msg.setLu(true);
            return ResponseEntity.ok(repo.save(msg));
        }).orElse(ResponseEntity.notFound().build());
    }

    // ─── Marquer tous comme lus ───────────────────────────────────────────────
    @PatchMapping("/read-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> markAllRead() {
        List<ContactMessageEntity> unread = repo.findAllByOrderByDateEnvoiDesc()
            .stream().filter(m -> !m.isLu()).toList();
        unread.forEach(m -> m.setLu(true));
        repo.saveAll(unread);
        return ResponseEntity.ok(Map.of("message", "Tous les messages marqués comme lus"));
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
