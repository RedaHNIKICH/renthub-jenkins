package fr.norsys.renthub.backend.clients.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidLegalStatusException extends RuntimeException {

  public InvalidLegalStatusException(String legalStatus) {
    super(String.format("Legal status '%s' is not supported", legalStatus));
  }
}