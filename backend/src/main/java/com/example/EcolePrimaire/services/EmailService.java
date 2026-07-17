package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.entities.PasswordResetToken;
import com.example.EcolePrimaire.entities.UserEntity;
import com.example.EcolePrimaire.repository.PasswordResetTokenRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender, UserRepository userRepository,
                        PasswordResetTokenRepository tokenRepository) {
        this.mailSender = mailSender;
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
    }

    @Async
    public void sendPasswordResetEmail(String email) {
        Optional<UserEntity> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) return;

        UserEntity user = userOpt.get();

        // Delete any existing tokens for this user
        tokenRepository.deleteByUser_Id(user.getId());

        // Create new token
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setToken(UUID.randomUUID().toString());
        resetToken.setUser(user);
        resetToken.setExpiryDate(LocalDateTime.now().plusHours(1));
        resetToken.setUsed(false);
        tokenRepository.save(resetToken);

        // Send email
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(email);
        message.setSubject("Réinitialisation de votre mot de passe");
        message.setText("Cliquez sur ce lien pour réinitialiser votre mot de passe:\n\n" +
            "http://localhost:4200/reset-password?token=" + resetToken.getToken() + "\n\n" +
            "Ce lien expire dans 1 heure.");
        try {
            mailSender.send(message);
        } catch (RuntimeException ex) {
            log.warn("Email reset password non envoyé à {}: {}", email, ex.getMessage());
        }
    }

    @Async
    public void sendSimpleEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
        } catch (RuntimeException ex) {
            log.warn("Email non envoyé à {} ({}): {}", to, subject, ex.getMessage());
        }
    }
}
