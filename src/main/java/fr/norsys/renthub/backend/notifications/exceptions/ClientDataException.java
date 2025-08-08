package fr.norsys.renthub.backend.notifications.exceptions;

public class ClientDataException extends EmailServiceException {

    public ClientDataException(String message, Throwable cause) {
        super(message, cause);
    }
}