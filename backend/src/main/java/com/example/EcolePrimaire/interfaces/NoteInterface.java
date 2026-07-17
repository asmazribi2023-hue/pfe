package com.example.EcolePrimaire.interfaces;

import com.example.EcolePrimaire.entities.NoteEntity;
import java.util.List;

public interface NoteInterface {
    NoteEntity ajouterNote(NoteEntity note);
    List<NoteEntity> getAllNotes();
    List<NoteEntity> getNotesByEleve(Long eleveId);
    NoteEntity updateNote(Long id, NoteEntity note);
    void supprimerNote(Long id);
    Double calculerMoyenne();
    Double calculerMoyenneEleve(Long eleveId);
    byte[] generateBulletin(Long eleveId) throws Exception;
}