package com.example.EcolePrimaire.services;

import com.example.EcolePrimaire.entities.ClasseEntity;
import com.example.EcolePrimaire.entities.DevoirEntity;
import com.example.EcolePrimaire.entities.EmploiDeTempsEntity;
import com.example.EcolePrimaire.exception.ConflictException;
import com.example.EcolePrimaire.repository.AnnonceRepository;
import com.example.EcolePrimaire.repository.ClasseRepository;
import com.example.EcolePrimaire.repository.EleveRepository;
import com.example.EcolePrimaire.repository.DevoirRepository;
import com.example.EcolePrimaire.repository.EmploiDeTempsRepository;
import com.example.EcolePrimaire.repository.EnseignantRepository;
import com.example.EcolePrimaire.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClasseServiceTest {

    @Mock
    private ClasseRepository classeRepository;
    @Mock
    private EleveRepository eleveRepository;
    @Mock
    private EnseignantRepository enseignantRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmploiDeTempsRepository emploiDeTempsRepository;
    @Mock
    private DevoirRepository emploiDeDevoirRepository;
    @Mock
    private AnnonceRepository annonceRepository;

    private ClasseService classeService;

    @BeforeEach
    void setUp() {
        classeService = new ClasseService(
            classeRepository,
            eleveRepository,
            enseignantRepository,
            userRepository,
            emploiDeTempsRepository,
            emploiDeDevoirRepository,
            annonceRepository
        );
    }

    @Test
    void deleteShouldThrowConflictWhenClassHasTimetableSlots() {
        Long classId = 10L;
        ClasseEntity classe = new ClasseEntity();
        classe.setId(classId);

        when(classeRepository.findById(classId)).thenReturn(Optional.of(classe));
        when(eleveRepository.findByClasse_Id(classId)).thenReturn(List.of());
        when(emploiDeTempsRepository.findByClasseId(classId)).thenReturn(List.of(new EmploiDeTempsEntity()));

        assertThrows(ConflictException.class, () -> classeService.delete(classId));
        verify(classeRepository, never()).deleteById(anyLong());
    }

    @Test
    void deleteShouldThrowConflictWhenClassHasHomework() {
        Long classId = 11L;
        ClasseEntity classe = new ClasseEntity();
        classe.setId(classId);

        when(classeRepository.findById(classId)).thenReturn(Optional.of(classe));
        when(eleveRepository.findByClasse_Id(classId)).thenReturn(List.of());
        when(emploiDeTempsRepository.findByClasseId(classId)).thenReturn(List.of());
        when(emploiDeDevoirRepository.findByClasse_Id(classId)).thenReturn(List.of(new DevoirEntity()));

        assertThrows(ConflictException.class, () -> classeService.delete(classId));
        verify(classeRepository, never()).deleteById(anyLong());
    }

    @Test
    void deleteShouldThrowConflictWhenClassHasAnnouncements() {
        Long classId = 12L;
        ClasseEntity classe = new ClasseEntity();
        classe.setId(classId);

        when(classeRepository.findById(classId)).thenReturn(Optional.of(classe));
        when(eleveRepository.findByClasse_Id(classId)).thenReturn(List.of());
        when(emploiDeTempsRepository.findByClasseId(classId)).thenReturn(List.of());
        when(emploiDeDevoirRepository.findByClasse_Id(classId)).thenReturn(List.of());
        when(annonceRepository.existsByClasse_Id(classId)).thenReturn(true);

        assertThrows(ConflictException.class, () -> classeService.delete(classId));
        verify(classeRepository, never()).deleteById(anyLong());
    }
}
