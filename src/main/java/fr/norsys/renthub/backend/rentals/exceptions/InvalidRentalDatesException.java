package fr.norsys.renthub.backend.rentals.exceptions;

public class InvalidRentalDatesException extends RuntimeException {
    public InvalidRentalDatesException(String message) {
        super(message);
    }
} 