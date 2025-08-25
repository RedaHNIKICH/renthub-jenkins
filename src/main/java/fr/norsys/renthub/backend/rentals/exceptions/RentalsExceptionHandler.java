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
        body.put("messageKey", "rental.error.notFound");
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
        body.put("messageKey", "payment.error.notFound");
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
        body.put("messageKey", "rental.error.dateOverlap");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(InvalidRentalDatesException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidRentalDates(InvalidRentalDatesException ex, WebRequest request) {
        log.error("Invalid rental dates", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.BAD_REQUEST.value());
        body.put("error", HttpStatus.BAD_REQUEST.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("messageKey", "rental.error.invalidDates");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(VehicleNotAvailableException.class)
    public ResponseEntity<Map<String, Object>> handleVehicleNotAvailable(VehicleNotAvailableException ex, WebRequest request) {
        log.error("Vehicle not available", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.CONFLICT.value());
        body.put("error", "CONFLICT");
        body.put(MESSAGE, ex.getMessage());
        body.put("messageKey", "rental.error.vehicleNotAvailable");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex, WebRequest request) {
        log.error("Validation error", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.BAD_REQUEST.value());
        body.put("error", HttpStatus.BAD_REQUEST.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("messageKey", "rental.error.validation");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException ex, WebRequest request) {
        log.error("Unexpected error", ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.BAD_REQUEST.value());
        body.put("error", HttpStatus.BAD_REQUEST.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("messageKey", "rental.error.unknown");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MissingFieldException.class)
    public ResponseEntity<Map<String, Object>> handleMissingField(MissingFieldException ex, WebRequest request) {
        log.error("Missing field: {}", ex.getFieldName(), ex);
        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.BAD_REQUEST.value());
        body.put("error", HttpStatus.BAD_REQUEST.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("messageKey", "rental.error.missingField");
        body.put("fieldName", ex.getFieldName());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }
}


