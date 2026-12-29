package mg.rkmadagascar.gestionautomobile.service;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Enregistre chaque écriture (création, modification, suppression) faite par un utilisateur connecté,
 * y compris les tentatives refusées. Le contenu envoyé n'est jamais enregistré (mots de passe...).
 */
@Component
@RequiredArgsConstructor
public class ActivityLogFilter extends OncePerRequestFilter {

    /** Attribut de requête : un contrôleur peut y mettre une description plus claire que l'URL. */
    public static final String DETAIL_ATTRIBUTE = ActivityLogFilter.class.getName() + ".detail";

    private static final Map<String, String> ACTIONS = Map.of(
            "POST", "CREER", "PUT", "MODIFIER", "PATCH", "MODIFIER", "DELETE", "SUPPRIMER");

    private static final Map<String, AppModule> MODULES = new LinkedHashMap<>();

    static {
        for (String path : new String[] {"/api/cars", "/api/car-medias", "/api/stock-movements", "/api/noticeds"}) {
            MODULES.put(path, AppModule.VEHICULES);
        }
        for (String path : new String[] {"/api/documents", "/api/invoices", "/api/contracts"}) {
            MODULES.put(path, AppModule.DOCUMENTS);
        }
        for (String path : new String[] {"/api/faqs", "/api/medias", "/api/contacts"}) {
            MODULES.put(path, AppModule.CONTENU_SITE);
        }
        for (String path : new String[] {"/api/users", "/api/admin"}) {
            MODULES.put(path, AppModule.UTILISATEURS);
        }
        MODULES.put("/api/reservations", AppModule.RESERVATIONS);
        MODULES.put("/api/sales", AppModule.VENTES);
        MODULES.put("/api/payments", AppModule.PAIEMENTS);
        MODULES.put("/api/expences", AppModule.DEPENSES);
        MODULES.put("/api/messages", AppModule.MESSAGES);
    }

    private final ActivityLogService activityLogService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !ACTIONS.containsKey(request.getMethod())
                || !uri.startsWith("/api/") || uri.startsWith("/api/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        // Lu avant l'action : elle peut changer l'email du compte connecté ou supprimer des comptes.
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            filterChain.doFilter(request, response);
            return;
        }
        String email = authentication.getName();
        String userId = activityLogService.findUserId(email);
        String role = authentication.getAuthorities().stream()
                .map(granted -> granted.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst().orElse(null);

        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        try {
            filterChain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            Object detail = request.getAttribute(DETAIL_ATTRIBUTE);
            activityLogService.record(userId, email, role, moduleOf(request.getRequestURI()),
                    ACTIONS.get(request.getMethod()),
                    detail == null ? request.getMethod() + " " + request.getRequestURI() : detail.toString(),
                    status);
        }
    }

    private static String moduleOf(String uri) {
        return MODULES.entrySet().stream()
                .filter(entry -> uri.equals(entry.getKey()) || uri.startsWith(entry.getKey() + "/"))
                .map(entry -> entry.getValue().name())
                .findFirst()
                .orElse(AppModule.PARAMETRES.name()); // marques, statuts, rôles, entreprise...
    }
}
