package fr.norsys.renthub.backend.invoices.exceptions;

public class InvoiceGenerationException extends RuntimeException {
    public InvoiceGenerationException(String message) {
        super(message);
    }
}