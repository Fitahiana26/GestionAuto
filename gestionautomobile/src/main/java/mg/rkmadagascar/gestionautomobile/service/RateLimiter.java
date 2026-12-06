package mg.rkmadagascar.gestionautomobile.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Compteurs en mémoire par fenêtre de temps fixe (connexion, inscription, messages).
 * Suffisant pour une seule instance du backend ; avec plusieurs instances,
 * il faudrait un stockage partagé (Redis, base de données...).
 */
@Component
public class RateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    /** Vrai si la clé a déjà atteint {@code max} événements dans la fenêtre en cours. */
    public boolean isBlocked(String key, int max, Duration window) {
        Window current = windows.get(key);
        return current != null && !current.isExpired(Instant.now()) && current.count() >= max;
    }

    /** Compte un événement pour la clé. */
    public void record(String key, Duration window) {
        Instant now = Instant.now();
        windows.compute(key, (k, current) ->
                current == null || current.isExpired(now)
                        ? new Window(now, window, 1)
                        : new Window(current.start(), current.duration(), current.count() + 1));
        cleanupIfNeeded(now);
    }

    public void reset(String key) {
        windows.remove(key);
    }

    /** Compte un événement, ou répond 429 si la limite est déjà atteinte. */
    public void consumeOrThrow(String key, int max, Duration window, String message) {
        if (isBlocked(key, max, window)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, message);
        }
        record(key, window);
    }

    private void cleanupIfNeeded(Instant now) {
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.entrySet().removeIf(entry -> entry.getValue().isExpired(now));
        }
    }

    private record Window(Instant start, Duration duration, int count) {
        boolean isExpired(Instant now) {
            return !now.isBefore(start.plus(duration));
        }
    }
}
