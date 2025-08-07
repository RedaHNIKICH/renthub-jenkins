package fr.norsys.renthub.backend.providers.exceptions;

public class ProviderEmailExistsException extends RuntimeException {
    public ProviderEmailExistsException(String message) {
        super(message);
    }
}