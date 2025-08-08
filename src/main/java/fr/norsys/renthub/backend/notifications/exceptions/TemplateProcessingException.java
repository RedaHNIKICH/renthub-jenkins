package fr.norsys.renthub.backend.notifications.exceptions;

public class TemplateProcessingException extends EmailServiceException {

    public TemplateProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}