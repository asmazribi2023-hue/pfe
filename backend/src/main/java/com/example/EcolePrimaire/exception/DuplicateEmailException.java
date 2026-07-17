package com.example.EcolePrimaire.exception;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("Email déjà utilisé");
    }
}
