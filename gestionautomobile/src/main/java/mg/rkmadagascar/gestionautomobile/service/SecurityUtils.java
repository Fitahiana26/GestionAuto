package mg.rkmadagascar.gestionautomobile.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Droits de l'utilisateur de la requête en cours. */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static boolean isSuperAdmin() {
        return hasAuthority(SecurityContextHolder.getContext().getAuthentication(), "ROLE_" + RoleNames.SUPER_ADMIN);
    }

    public static boolean hasAuthority(Authentication authentication, String authority) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }
}
