package com.example.EcolePrimaire;

import com.example.EcolePrimaire.entities.AdminEntity;
import com.example.EcolePrimaire.entities.ParentEntity;
import com.example.EcolePrimaire.repository.UserRepository;
import com.example.EcolePrimaire.repository.ParentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication(scanBasePackages = "com.example.EcolePrimaire")
@EnableAsync
public class EcolePrimaireApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcolePrimaireApplication.class, args);
    }

    @Bean
    CommandLineRunner start(UserRepository userRepo, ParentRepository parentRepo, PasswordEncoder passwordEncoder) {
        return args -> {
            // Créer/mettre à jour le compte admin
            userRepo.findByEmail("admin@gmail.com").ifPresentOrElse(
                admin -> {
                    admin.setMotDePasse(passwordEncoder.encode("admin"));
                    admin.setRole("ADMIN");
                    admin.setActive(true);
                    userRepo.save(admin);
                    System.out.println("✅ Default Admin credentials ensured: admin@gmail.com / admin");
                },
                () -> {
                    AdminEntity admin = new AdminEntity();
                    admin.setEmail("admin@gmail.com");
                    admin.setMotDePasse(passwordEncoder.encode("admin"));
                    admin.setNom("Admin");
                    admin.setPrenom("System");
                    admin.setRole("ADMIN");
                    userRepo.save(admin);
                    System.out.println("✅ Default Admin created: admin@gmail.com / admin");
                }
            );
            
            // Créer/mettre à jour le compte parent de test
            parentRepo.findByEmail("parent@test.com").ifPresentOrElse(
                parent -> {
                    parent.setMotDePasse(passwordEncoder.encode("test123"));
                    parent.setActive(true);
                    parentRepo.save(parent);
                    System.out.println("✅ Default Parent credentials ensured: parent@test.com / test123");
                },
                () -> {
                    ParentEntity parent = new ParentEntity();
                    parent.setEmail("parent@test.com");
                    parent.setMotDePasse(passwordEncoder.encode("test123"));
                    parent.setNom("Parent");
                    parent.setPrenom("Test");
                    parent.setTelephone("0123456789");
                    parent.setActive(true);
                    parentRepo.save(parent);
                    System.out.println("✅ Default Parent created: parent@test.com / test123");
                }
            );
        };
    }
}
