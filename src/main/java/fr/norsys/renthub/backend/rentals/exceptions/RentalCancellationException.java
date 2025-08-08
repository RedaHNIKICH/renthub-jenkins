package fr.norsys.renthub.backend.rentals.exceptions;

public class RentalCancellationException extends RuntimeException {
    public RentalCancellationException(String message) {
        super(message);
    }
}