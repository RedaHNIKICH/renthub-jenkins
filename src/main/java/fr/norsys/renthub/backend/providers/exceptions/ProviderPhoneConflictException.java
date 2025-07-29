package fr.norsys.renthub.backend.providers.exceptions;

public class ProviderPhoneConflictException extends RuntimeException {
    public ProviderPhoneConflictException(String message) {
        super(message);
    }
}