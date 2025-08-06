package fr.norsys.renthub.backend.maintenances.exceptions;

public class InvalidMaintenanceDateException extends RuntimeException {
    
    public InvalidMaintenanceDateException(String message) {
        super(message);
    }
    
    public InvalidMaintenanceDateException(String message, Throwable cause) {
        super(message, cause);
    }
} 