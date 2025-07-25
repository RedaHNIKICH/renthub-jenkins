package fr.norsys.renthub.backend.clients.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ClientDocumentConflictException extends RuntimeException {

    private final String documentType;
    private final String documentValue;

    public ClientDocumentConflictException(String documentType, String documentValue) {
        super(String.format("%s '%s' already exists", documentType, documentValue));
        this.documentType = documentType;
        this.documentValue = documentValue;
    }

    public ClientDocumentConflictException(String message) {
        super(message);
        this.documentType = null;
        this.documentValue = null;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getDocumentValue() {
        return documentValue;
    }
}