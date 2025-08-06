package fr.norsys.renthub.backend.maintenances.exceptions;

public class InvalidMaintenanceStatusException extends RuntimeException {
    
    public InvalidMaintenanceStatusException(String message) {
        super(message);
    }
    
    public InvalidMaintenanceStatusException(String message, Throwable cause) {
        super(message, cause);
    }
} 