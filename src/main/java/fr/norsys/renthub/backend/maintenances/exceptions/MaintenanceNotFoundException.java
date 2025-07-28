package fr.norsys.renthub.backend.maintenances.exceptions;

public class MaintenanceNotFoundException extends RuntimeException {
    public MaintenanceNotFoundException(String message) {
        super(message);
    }
}