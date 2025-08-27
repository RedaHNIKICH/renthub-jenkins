package fr.norsys.renthub.backend.maintenances.exceptions;

public class MaintenanceVehicleConflictException extends RuntimeException {
    public MaintenanceVehicleConflictException(String message) {
        super(message);
    }
}