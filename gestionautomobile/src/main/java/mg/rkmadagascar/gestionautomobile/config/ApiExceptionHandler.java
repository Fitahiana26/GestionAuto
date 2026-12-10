package mg.rkmadagascar.gestionautomobile.config;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Réponses d'erreur de l'API : même forme que la réponse par défaut de Spring
 * (timestamp, status, error, path), plus le champ "message" que le frontend affiche.
 * Seuls les messages écrits volontairement dans le code (ResponseStatusException) sont renvoyés :
 * le détail technique d'une erreur de base de données reste dans les logs du serveur.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(
            ResponseStatusException exception, HttpServletRequest request) {
        HttpStatusCode status = exception.getStatusCode();
        if (status.is5xxServerError()) {
            LOG.error("Erreur {} sur {} : {}", status.value(), request.getRequestURI(), exception.getReason(), exception);
        }
        return body(status, exception.getReason(), request);
    }

    /** Contrainte de base violée (doublon, référence utilisée ailleurs...) : conflit, pas erreur 500. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrity(
            DataIntegrityViolationException exception, HttpServletRequest request) {
        LOG.warn("Contrainte de base de données violée sur {} : {}",
                request.getRequestURI(), exception.getMostSpecificCause().getMessage());
        return body(HttpStatus.CONFLICT,
                "Opération refusée : ces données sont en double ou encore utilisées par d'autres enregistrements",
                request);
    }

    private static ResponseEntity<Map<String, Object>> body(
            HttpStatusCode status, String message, HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        HttpStatus known = HttpStatus.resolve(status.value());
        body.put("error", known == null ? "Error" : known.getReasonPhrase());
        if (message != null && !message.isBlank()) {
            body.put("message", message);
        }
        body.put("path", request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
