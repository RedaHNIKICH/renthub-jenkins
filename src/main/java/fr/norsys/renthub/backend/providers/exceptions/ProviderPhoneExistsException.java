package fr.norsys.renthub.backend.providers.exceptions;

public class ProviderPhoneExistsException extends RuntimeException {
    public ProviderPhoneExistsException(String message) {
        super(message);
    }
}