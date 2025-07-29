package fr.norsys.renthub.backend.maintenances.exceptions;

public class NoProvidersAssociatedException extends RuntimeException {
    public NoProvidersAssociatedException(String message) {
        super(message);
    }
}