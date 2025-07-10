package fr.norsys.renthub.backend.auth.exceptions;

import org.springframework.http.HttpStatus;

public class KeycloakUserCreationException extends RuntimeException {
    private final HttpStatus httpStatus;

    public KeycloakUserCreationException(String message) {
        super(message);
        this.httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    public KeycloakUserCreationException(String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
