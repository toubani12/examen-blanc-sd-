package ma.enset.sdia.inventory.web;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.messaging.interceptors.JSR303ViolationException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.axonframework.queryhandling.QueryExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletionException;

/** Traduit les erreurs metier remontees par Axon en reponses HTTP lisibles. */
@RestControllerAdvice
public class RestErrorHandler {

    @ExceptionHandler({CommandExecutionException.class, QueryExecutionException.class, IllegalArgumentException.class,
            IllegalStateException.class, AggregateNotFoundException.class, JSR303ViolationException.class})
    public ResponseEntity<Map<String, Object>> business(Exception e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(CompletionException.class)
    public ResponseEntity<Map<String, Object>> completion(CompletionException e) {
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        return body(HttpStatus.BAD_REQUEST, cause.getMessage());
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("status", status.value(), "error", String.valueOf(message), "timestamp", Instant.now().toString()));
    }
}
