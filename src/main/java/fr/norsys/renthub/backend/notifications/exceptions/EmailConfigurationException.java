package fr.norsys.renthub.backend.notifications.exceptions;

public class EmailConfigurationException extends EmailServiceException {

    public EmailConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}