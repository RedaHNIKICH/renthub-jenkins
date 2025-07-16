package fr.norsys.renthub.backend.vehicles.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class VehiclePlateNumberConflictException extends RuntimeException {
    public VehiclePlateNumberConflictException(String message) {
        super(message);
    }
} 