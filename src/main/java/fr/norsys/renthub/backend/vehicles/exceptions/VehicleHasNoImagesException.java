package fr.norsys.renthub.backend.vehicles.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class VehicleHasNoImagesException extends RuntimeException {
    public VehicleHasNoImagesException(String message) {
        super(message);
    }
} 