package fr.norsys.renthub.backend.rentals.exceptions;

public class MissingFieldException extends RuntimeException {
    private final String fieldName;
    public MissingFieldException(String fieldName, String message) {
        super(message);
        this.fieldName = fieldName;
    }
    public String getFieldName() {
        return fieldName;
    }
}
