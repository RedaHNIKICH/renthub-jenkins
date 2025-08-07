package fr.norsys.renthub.backend.providers.exceptions;

public class InvalidProviderDataException extends RuntimeException {
    public InvalidProviderDataException(String message) {
        super(message);
    }
}