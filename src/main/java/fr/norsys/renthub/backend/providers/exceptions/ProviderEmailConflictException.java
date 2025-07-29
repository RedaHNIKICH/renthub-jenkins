package fr.norsys.renthub.backend.providers.exceptions;

public class ProviderEmailConflictException extends RuntimeException {
    public ProviderEmailConflictException(String message) {
        super(message);
    }
}