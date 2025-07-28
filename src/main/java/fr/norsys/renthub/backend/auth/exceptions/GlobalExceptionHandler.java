package fr.norsys.renthub.backend.auth.exceptions;

import fr.norsys.renthub.backend.clients.exceptions.ClientDocumentConflictException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String STATUS = "status";
    private static final String MESSAGE = "message";
    private static final String TIMESTAMP = "timestamp";

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            @NonNull org.springframework.http.HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request) {

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(fieldName, message);
        });

        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.BAD_REQUEST.value());
        body.put("errors", errors);
        body.put(MESSAGE, "Validation failed");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());

        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(KeycloakUserCreationException.class)
    public ResponseEntity<Map<String, Object>> handleKeycloakUserCreationException(KeycloakUserCreationException ex, WebRequest request) {
        log.error("Keycloak user creation error", ex);

        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, ex.getHttpStatus().value());
        body.put("error", ex.getHttpStatus().getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());

        return new ResponseEntity<>(body, ex.getHttpStatus());
    }

    @ExceptionHandler(ClientDocumentConflictException.class)
    public ResponseEntity<Map<String, Object>> handleClientDocumentConflictException(ClientDocumentConflictException ex, WebRequest request) {
        log.error("Client document conflict error", ex);

        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.CONFLICT.value());
        body.put("error", HttpStatus.CONFLICT.getReasonPhrase());
        body.put(MESSAGE, ex.getMessage());
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());

        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException ex, WebRequest request) {
        log.error("Runtime error occurred", ex);

        Map<String, Object> body = new HashMap<>();
        
        if (ex.getMessage() != null && ex.getMessage().contains("non trouvé")) {
            body.put(STATUS, HttpStatus.NOT_FOUND.value());
            body.put("error", HttpStatus.NOT_FOUND.getReasonPhrase());
            body.put(MESSAGE, ex.getMessage());
        } else {
            body.put(STATUS, HttpStatus.INTERNAL_SERVER_ERROR.value());
            body.put("error", HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase());
            body.put(MESSAGE, "An unexpected error occurred");
        }
        
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());

        return new ResponseEntity<>(body, 
            ex.getMessage() != null && ex.getMessage().contains("non trouvé") 
                ? HttpStatus.NOT_FOUND 
                : HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleAllExceptions(Exception ex, WebRequest request) {
        log.error("Unexpected error occurred", ex);

        Map<String, Object> body = new HashMap<>();
        body.put(STATUS, HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.put("error", HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase());
        body.put(MESSAGE, "An unexpected error occurred");
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put(TIMESTAMP, System.currentTimeMillis());

        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
