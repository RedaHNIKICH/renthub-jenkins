package fr.norsys.renthub.backend.maintenances.exceptions;

public class VehicleInMaintenanceException extends RuntimeException {
    public VehicleInMaintenanceException(String message) {
        super(message);
    }
}