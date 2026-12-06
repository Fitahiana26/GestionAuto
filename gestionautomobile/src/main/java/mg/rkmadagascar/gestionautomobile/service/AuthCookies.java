package mg.rkmadagascar.gestionautomobile.service;

import java.time.Duration;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Cookie qui transporte le JWT pour le frontend.
 * HttpOnly : le JavaScript de la page ne peut pas le lire (un script injecté ne peut pas le voler).
 * SameSite=Strict : le navigateur ne l'envoie pas depuis un autre site (protection CSRF).
 */
@Component
public class AuthCookies {

    /** En-tête exigé pour toute écriture authentifiée par cookie (protection CSRF supplémentaire). */
    public static final String CSRF_HEADER = "X-Requested-With";
    public static final String CSRF_HEADER_VALUE = "XMLHttpRequest";

    @Getter
    private final String name;
    private final boolean secure;
    private final Duration maxAge;

    public AuthCookies(
            @Value("${app.auth.cookie-name:access_token}") String name,
            @Value("${app.auth.cookie-secure:true}") boolean secure,
            JwtService jwtService) {
        this.name = name;
        this.secure = secure;
        this.maxAge = Duration.ofMillis(jwtService.getExpirationMillis());
    }

    public ResponseCookie create(String token) {
        return base(token).maxAge(maxAge).build();
    }

    public ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/api");
    }
}
