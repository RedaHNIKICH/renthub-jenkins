package fr.norsys.renthub.backend.rentals.exceptions;

public class RentalDateOverlapException extends RuntimeException {
    
    public RentalDateOverlapException(String message) {
        super(message);
    }
    
    public RentalDateOverlapException(String message, Throwable cause) {
        super(message, cause);
    }
}
