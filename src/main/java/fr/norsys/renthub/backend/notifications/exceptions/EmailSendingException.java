package fr.norsys.renthub.backend.notifications.exceptions;

public class EmailSendingException extends EmailServiceException {
    public EmailSendingException(String message, Throwable cause) {
        super(message, cause);
    }
}