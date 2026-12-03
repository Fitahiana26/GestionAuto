package mg.rkmadagascar.gestionautomobile.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Règles communes pour les emails et mots de passe, appliquées à toutes les
 * créations et modifications de comptes.
 */
public final class CredentialRules {

    public static final int MIN_PASSWORD_LENGTH = 8;
    /** BCrypt ignore tout ce qui dépasse 72 octets. */
    private static final int MAX_PASSWORD_BYTES = 72;
    /** Taille de la colonne users.email. */
    private static final int MAX_EMAIL_LENGTH = 50;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private CredentialRules() {
    }

    /** Email en minuscules, sans espaces autour : c'est la seule forme stockée en base. */
    public static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw badRequest("L'email est obligatoire");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(normalized).matches()) {
            throw badRequest("Email invalide");
        }
        return normalized;
    }

    public static void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw badRequest("Le mot de passe est obligatoire");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw badRequest("Le mot de passe doit contenir au moins " + MIN_PASSWORD_LENGTH + " caractères");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw badRequest("Le mot de passe est trop long");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
