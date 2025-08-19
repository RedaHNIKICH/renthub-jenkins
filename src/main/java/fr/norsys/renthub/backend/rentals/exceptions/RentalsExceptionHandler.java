package fr.norsys.renthub.backend.rentals.exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice(basePackages = "fr.norsys.renthub.backend.rentals")
public class RentalsExceptionHandler {

    private static final String STATUS = "status";
    private static final String MESSAGE = "message";
    private static final String TIMESTAMP = "timestamp";

    @ExceptionHandler(RentalNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleRentalNotFound(RentalNotFoundException ex, WebRequest request) {
        log.error("Rental not found", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.NOT_FOUND.value());
        body.put("error", HttpStatus.NOT_FOUND.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handlePaymentNotFound(PaymentNotFoundException ex, WebRequest request) {
        log.error("Payment not found", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.NOT_FOUND.value());
        body.put("error", HttpStatus.NOT_FOUND.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }
    
    @ExceptionHandler(RentalDateOverlapException.class)
    public ResponseEntity<Map<String, Object>> handleRentalDateOverlap(RentalDateOverlapException ex, WebRequest request) {
        log.error("Rental date overlap detected", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.CONFLICT.value());
        body.put("error", "CONFLICT");
        body.put(MESSAGE, ex.getMessage());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }
}


