package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.entities.ClasseEntity;
import com.example.EcolePrimaire.entities.DevoirEntity;
import com.example.EcolePrimaire.entities.EnseignantEntity;
import com.example.EcolePrimaire.repository.ClasseRepository;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.DevoirRepository;
import com.example.EcolePrimaire.repository.MatiereRepository;
import com.example.EcolePrimaire.repository.ParentRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmploiDeDevoirServiceTest {

    @Mock
    private DevoirRepository devoirRepository;
    @Mock
    private ClasseRepository classeRepository;
    @Mock
    private MatiereRepository matiereRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EleveRepository eleveRepository;
    @Mock
    private ParentRepository parentRepository;
    @Mock
    private EmailService emailService;

    private DevoirService emploiDeDevoirService;

    @BeforeEach
    void setUp() {
        emploiDeDevoirService = new DevoirService(
            devoirRepository,
            classeRepository,
            matiereRepository,
            userRepository,
            eleveRepository,
            parentRepository,
            emailService
        );
    }

    @Test
    void updateShouldAllowTeacherWhenHomeworkBelongsToOwnClassAndAuthorIsNull() {
        EnseignantEntity teacher = new EnseignantEntity();
        teacher.setId(30L);
        teacher.setEmail("teacher@test.com");
        teacher.setRole("ENSEIGNANT");

        ClasseEntity classe = new ClasseEntity();
        classe.setId(40L);
        classe.getEnseignants().add(teacher);

        DevoirEntity devoir = new DevoirEntity();
        devoir.setId(50L);
        devoir.setClasse(classe);
        devoir.setEnseignant(null);

        when(devoirRepository.findById(50L)).thenReturn(Optional.of(devoir));
        when(userRepository.findByEmail("teacher@test.com")).thenReturn(Optional.of(teacher));
        when(devoirRepository.save(any(DevoirEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Authentication auth = new UsernamePasswordAuthenticationToken(
            "teacher@test.com",
            "x",
            List.of(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"))
        );

        assertDoesNotThrow(() -> emploiDeDevoirService.update(50L, null, null, null, null, null, null, auth));
        verify(devoirRepository).save(any(DevoirEntity.class));
    }

    @Test
    void updateShouldRejectTeacherWhenHomeworkIsOutsideOwnedClass() {
        EnseignantEntity teacher = new EnseignantEntity();
        teacher.setId(30L);
        teacher.setEmail("teacher@test.com");
        teacher.setRole("ENSEIGNANT");

        EnseignantEntity anotherTeacher = new EnseignantEntity();
        anotherTeacher.setId(31L);
        anotherTeacher.setEmail("other@test.com");
        anotherTeacher.setRole("ENSEIGNANT");

        ClasseEntity classe = new ClasseEntity();
        classe.setId(41L);
        classe.getEnseignants().add(anotherTeacher);

        DevoirEntity devoir = new DevoirEntity();
        devoir.setId(51L);
        devoir.setClasse(classe);
        devoir.setEnseignant(null);

        when(devoirRepository.findById(51L)).thenReturn(Optional.of(devoir));
        when(userRepository.findByEmail("teacher@test.com")).thenReturn(Optional.of(teacher));

        Authentication auth = new UsernamePasswordAuthenticationToken(
            "teacher@test.com",
            "x",
            List.of(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"))
        );

        assertThrows(AccessDeniedException.class,
            () -> emploiDeDevoirService.update(51L, null, null, null, null, null, null, auth));
    }
}
