package fr.norsys.renthub.backend.clients.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ClientAlreadyArchivedException extends RuntimeException {

    public ClientAlreadyArchivedException(Long clientId) {
        super(String.format("Client with ID %d is already archived", clientId));
    }
}