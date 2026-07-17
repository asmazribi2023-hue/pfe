package com.example.EcolePrimaire.controller;

import com.example.EcolePrimaire.DTO.LoginRequest;
import com.example.EcolePrimaire.entities.ContactMessageEntity;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.repository.ContactMessageRepository;
import com.example.EcolePrimaire.entities.PasswordResetToken;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.repository.PasswordResetTokenRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import com.example.EcolePrimaire.security.JWTGenerator;
import com.example.EcolePrimaire.services.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JWTGenerator jwtGenerator;
    private final EmailService emailService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ContactMessageRepository contactMessageRepository;

    @Value("${app.admin.email:admin@gmail.com}")
    private String adminEmail;

    public AuthController(AuthenticationManager authenticationManager,
                          UserRepository userRepository,
                          JWTGenerator jwtGenerator,
                          EmailService emailService,
                          PasswordResetTokenRepository passwordResetTokenRepository,
                          PasswordEncoder passwordEncoder,
                          ContactMessageRepository contactMessageRepository) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtGenerator = jwtGenerator;
        this.emailService = emailService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.contactMessageRepository = contactMessageRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        System.out.println("🔐 Login attempt for: " + request.getEmail());
        
        if (request.getEmail() == null || request.getMotDePasse() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Email et mot de passe obligatoires"));
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getMotDePasse())
            );

            String token = jwtGenerator.generateToken(authentication);
            System.out.println("✅ Token generated: " + token.substring(0, Math.min(30, token.length())) + "...");

            return userRepository.findByEmail(request.getEmail())
                    .map(user -> {
                        System.out.println("✅ User found: " + user.getEmail() + " (role: " + user.getRole() + ", userId: " + user.getId() + ")");
                        
                        // Construire la réponse avec HashMap pour pouvoir ajouter specialite
                        Map<String, Object> response = new HashMap<>();
                        response.put("token",     token);
                        response.put("tokenType", "Bearer");
                        response.put("email",     user.getEmail());
                        response.put("nom",       user.getNom());
                        response.put("prenom",    user.getPrenom());
                        response.put("telephone", user.getTelephone() != null ? user.getTelephone() : "");  // ✅ ajout
                        response.put("photoUrl",  user.getPhotoUrl()  != null ? user.getPhotoUrl()  : "");  // ✅ ajout
                        response.put("userId",    user.getId());
                        response.put("role",      normalizeRole(user.getRole()));

                        // ✅ Ajouter la spécialité si c'est un enseignant
                        if (user instanceof EnseignantEntity enseignant) {
                            response.put("specialite", enseignant.getSpecialite() != null
                                    ? enseignant.getSpecialite() : "");
                        }

                        System.out.println("✅ Login response: " + response);
                        return ResponseEntity.ok(response);
                    })
                    .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(Map.of("erreur", "Utilisateur introuvable")));

        } catch (BadCredentialsException e) {
            System.out.println("❌ Bad credentials for: " + request.getEmail());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("erreur", "Email ou mot de passe incorrect"));
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        if (email != null && !email.isBlank()) {
            emailService.sendPasswordResetEmail(email);
        }
        return ResponseEntity.ok(Map.of("message", "Si cet email existe, un lien de réinitialisation a été envoyé"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String newPassword = body.get("newPassword");

        if (newPassword == null || newPassword.length() < 8) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Le mot de passe doit contenir au moins 8 caractères"));
        }

        Optional<PasswordResetToken> tokenOpt = passwordResetTokenRepository.findByToken(token);
        if (tokenOpt.isEmpty() || tokenOpt.get().isUsed()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Token invalide"));
        }

        PasswordResetToken resetToken = tokenOpt.get();
        if (resetToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Token expiré"));
        }

        UserEntity user = resetToken.getUser();
        user.setMotDePasse(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        return ResponseEntity.ok(Map.of("message", "Mot de passe réinitialisé avec succès"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> body,
                                            Authentication authentication) {
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");

        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Non authentifié"));
        }
        if (oldPassword == null || oldPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Ancien mot de passe obligatoire"));
        }
        if (newPassword == null || newPassword.length() < 8) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Le mot de passe doit contenir au moins 8 caractères"));
        }

        UserEntity user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        if (!passwordEncoder.matches(oldPassword, user.getMotDePasse())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Ancien mot de passe incorrect"));
        }
        if (passwordEncoder.matches(newPassword, user.getMotDePasse())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Le nouveau mot de passe doit être différent"));
        }

        user.setMotDePasse(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Mot de passe modifié avec succès"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMe(Authentication authentication) {
        System.out.println("═══════════════════════════════════════");
        System.out.println("🔍 GET /auth/me appelé");
        System.out.println("Authentication: " + authentication);
        System.out.println("Principal: " + (authentication != null ? authentication.getName() : "NULL"));
        System.out.println("═══════════════════════════════════════");
        
        if (authentication == null) {
            System.out.println("❌ Authentication NULL - retour 401");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        String email = authentication.getName();
        System.out.println("📧 Recherche utilisateur: " + email);
        
        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    System.out.println("❌ Utilisateur non trouvé: " + email);
                    return new RuntimeException("Utilisateur non trouvé");
                });
        
        System.out.println("✅ Utilisateur trouvé: " + user.getEmail() + " (ID: " + user.getId() + ")");

        Map<String, Object> response = new HashMap<>();
        response.put("id",        user.getId());
        response.put("nom",       user.getNom()       != null ? user.getNom()       : "");
        response.put("prenom",    user.getPrenom()    != null ? user.getPrenom()    : "");
        response.put("email",     user.getEmail()     != null ? user.getEmail()     : "");
        response.put("telephone", user.getTelephone() != null ? user.getTelephone() : "");
        response.put("role",      normalizeRole(user.getRole()));
        response.put("photoUrl",  user.getPhotoUrl()  != null ? user.getPhotoUrl()  : "");

        // ✅ Inclure specialite dans /me aussi
        if (user instanceof EnseignantEntity enseignant) {
            response.put("specialite", enseignant.getSpecialite() != null
                    ? enseignant.getSpecialite() : "");
        }
        
        System.out.println("📤 Réponse envoyée: " + response);
        System.out.println("═══════════════════════════════════════");

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateMe(@RequestBody Map<String, String> body,
                                      Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UserEntity user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        if (body.containsKey("nom")       && !body.get("nom").isBlank())
            user.setNom(body.get("nom").trim());
        if (body.containsKey("prenom")    && !body.get("prenom").isBlank())
            user.setPrenom(body.get("prenom").trim());
        if (body.containsKey("telephone"))
            user.setTelephone(body.get("telephone").trim());
        if (body.containsKey("photoUrl"))
            user.setPhotoUrl(body.get("photoUrl").trim());

        userRepository.save(user);

        Map<String, Object> response = new HashMap<>();
        response.put("id",        user.getId());
        response.put("nom",       user.getNom()       != null ? user.getNom()       : "");
        response.put("prenom",    user.getPrenom()    != null ? user.getPrenom()    : "");
        response.put("email",     user.getEmail()     != null ? user.getEmail()     : "");
        response.put("telephone", user.getTelephone() != null ? user.getTelephone() : "");
        response.put("role",      normalizeRole(user.getRole()));
        response.put("photoUrl",  user.getPhotoUrl()  != null ? user.getPhotoUrl()  : "");
        response.put("message",   "Profil mis à jour avec succès");

        if (user instanceof EnseignantEntity enseignant) {
            response.put("specialite", enseignant.getSpecialite() != null
                    ? enseignant.getSpecialite() : "");
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/me/photo")
    public ResponseEntity<?> uploadPhoto(
            @RequestParam("photo") org.springframework.web.multipart.MultipartFile file,
            Authentication authentication,
            @org.springframework.beans.factory.annotation.Value("${app.upload.dir:uploads}") String uploadDir) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get(uploadDir);
            if (!java.nio.file.Files.exists(dir)) java.nio.file.Files.createDirectories(dir);
            String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            String ext = "";
            int dot = original.lastIndexOf('.');
            if (dot >= 0) ext = original.substring(dot);
            String filename = "avatar_" + java.util.UUID.randomUUID() + ext;
            java.nio.file.Files.copy(file.getInputStream(), dir.resolve(filename));
            String photoUrl = "uploads/" + filename;

            UserEntity user = userRepository.findByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
            user.setPhotoUrl(photoUrl);
            userRepository.save(user);

            return ResponseEntity.ok(Map.of("photoUrl", photoUrl));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("message", "Erreur upload photo: " + e.getMessage()));
        }
    }

    @PostMapping("/contact")
    public ResponseEntity<?> contact(@RequestBody Map<String, String> body) {
        String nom     = body.getOrDefault("nom",     "").trim();
        String email   = body.getOrDefault("email",   "").trim();
        String sujet   = body.getOrDefault("sujet",   "Demande de contact").trim();
        String message = body.getOrDefault("message", "").trim();

        if (nom.isBlank() || email.isBlank() || message.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Nom, email et message sont obligatoires."));
        }

        ContactMessageEntity contactMsg = new ContactMessageEntity();
        contactMsg.setNom(nom);
        contactMsg.setEmail(email);
        contactMsg.setSujet(sujet);
        contactMsg.setMessage(message);
        contactMessageRepository.save(contactMsg);

        String emailBody =
                "📬 Nouveau message depuis le formulaire de contact\n\n" +
                        "👤 Nom    : " + nom    + "\n" +
                        "📧 Email  : " + email  + "\n" +
                        "📌 Sujet  : " + sujet  + "\n\n" +
                        "💬 Message :\n" + message + "\n\n" +
                        "⚠️  Pour ajouter ce parent, connectez-vous à l'espace admin.\n" +
                        "🔗 http://localhost:4200/login";

        emailService.sendSimpleEmail(adminEmail, "📩 [École] Nouveau contact : " + nom, emailBody);
        emailService.sendSimpleEmail(email,
                "✅ Votre message a bien été reçu — École Primaire",
                "Bonjour " + nom + ",\n\nNous avons bien reçu votre message et nous vous répondrons dans les plus brefs délais.\n\nCordialement,\nL'équipe de l'École Primaire"
        );

        return ResponseEntity.ok(Map.of("message", "Message envoyé avec succès."));
    }

    private String normalizeRole(String role) {
        if (role == null) return "";
        String normalized = role.trim().toUpperCase();
        return normalized.startsWith("ROLE_") ? normalized.substring("ROLE_".length()) : normalized;
    }
}