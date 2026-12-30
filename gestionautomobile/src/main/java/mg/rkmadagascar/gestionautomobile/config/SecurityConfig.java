package mg.rkmadagascar.gestionautomobile.config;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import mg.rkmadagascar.gestionautomobile.service.ActivityLogFilter;
import mg.rkmadagascar.gestionautomobile.service.AppModule;
import mg.rkmadagascar.gestionautomobile.service.JwtAuthenticationFilter;
import mg.rkmadagascar.gestionautomobile.service.PermissionAction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final Map<HttpMethod, PermissionAction> METHOD_ACTIONS = Map.of(
            HttpMethod.GET, PermissionAction.CONSULTER,
            HttpMethod.POST, PermissionAction.CREER,
            HttpMethod.PUT, PermissionAction.MODIFIER,
            HttpMethod.PATCH, PermissionAction.MODIFIER,
            HttpMethod.DELETE, PermissionAction.SUPPRIMER);

    private static final Map<AppModule, List<String>> MODULE_PATHS = Map.of(
            AppModule.VEHICULES, List.of("/api/cars", "/api/car-medias", "/api/stock-movements", "/api/noticeds"),
            AppModule.RESERVATIONS, List.of("/api/reservations"),
            AppModule.VENTES, List.of("/api/sales"),
            AppModule.PAIEMENTS, List.of("/api/payments"),
            AppModule.DEPENSES, List.of("/api/expences"),
            AppModule.UTILISATEURS, List.of("/api/users"),
            AppModule.MESSAGES, List.of("/api/messages"),
            AppModule.DOCUMENTS, List.of("/api/documents", "/api/invoices", "/api/contracts"),
            AppModule.CONTENU_SITE, List.of("/api/faqs", "/api/medias", "/api/contacts"),
            AppModule.PARAMETRES, List.of("/api/entreprise", "/api/hero-slides", "/api/brands", "/api/categories", "/api/fuel-types",
                    "/api/statuses", "/api/payment-categories", "/api/payment-status", "/api/expense-categories",
                    "/api/movement-types", "/api/mouvement-reservations"));

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            ActivityLogFilter activityLogFilter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(authorize -> authorize
        // 0. Documentation OpenAPI / Swagger UI (les endpoints restent protégés par JWT)
        .requestMatchers(
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs",
                "/v3/api-docs/**").permitAll()

        // 1. Authentification
        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
        .requestMatchers("/api/auth/**").permitAll()

        // 2. Administration. La liste des voitures sert aussi aux formulaires de réservation et de dépense.
        .requestMatchers(HttpMethod.GET, "/api/admin/cars")
                .hasAnyAuthority("VEHICULES_CONSULTER", "RESERVATIONS_CREER", "DEPENSES_CREER")
        .requestMatchers(HttpMethod.GET, "/api/admin/cars/**").hasAuthority("VEHICULES_CONSULTER")
        .requestMatchers("/api/admin/**").hasRole("SUPER_ADMIN")

        // 3. Catalogue public (lecture seule)
        .requestMatchers(HttpMethod.GET,
                "/api/cars", "/api/cars/**",
                "/api/brands", "/api/brands/**",
                "/api/categories", "/api/categories/**",
                "/api/faqs", "/api/faqs/**",
                "/api/fuel-types", "/api/fuel-types/**",
                "/api/car-medias", "/api/car-medias/**",
                "/api/medias", "/api/medias/**",
                "/api/hero-slides").permitAll()

        // 4. Messages : envoyés par les clients uniquement
        .requestMatchers(HttpMethod.POST, "/api/messages").hasRole("CLIENT")

        // 5. Réservations : un client ne voit que les siennes (filtré par ReservationController).
        // Les listes globales doivent rester AVANT la règle ouverte aux clients.
        .requestMatchers(HttpMethod.GET,
                "/api/reservations/non-confirmees",
                "/api/reservations/confirmees",
                "/api/reservations/confirmees/sans-paiement").hasAuthority("RESERVATIONS_CONSULTER")
        .requestMatchers(HttpMethod.GET, "/api/reservations", "/api/reservations/**")
                .hasAnyAuthority("ROLE_CLIENT", "RESERVATIONS_CONSULTER")
        .requestMatchers(HttpMethod.POST, "/api/reservations")
                .hasAnyAuthority("ROLE_CLIENT", "RESERVATIONS_CREER")

        // 6. Cas particuliers des modules
        // Ajouter une photo peut faire partie de la création ou de la modification d'une voiture.
        .requestMatchers(HttpMethod.POST, "/api/car-medias", "/api/car-medias/**")
                .hasAnyAuthority("VEHICULES_CREER", "VEHICULES_MODIFIER")
        // Un acompte crée la vente et le paiement : il faut les deux droits.
        .requestMatchers(HttpMethod.POST, "/api/payments/acompte")
                .access(AuthorizationManagers.allOf(
                        AuthorityAuthorizationManager.hasAuthority("VENTES_CREER"),
                        AuthorityAuthorizationManager.hasAuthority("PAIEMENTS_CREER")))
        .requestMatchers(HttpMethod.GET, "/api/dashboard/stats").hasAuthority("TABLEAU_DE_BORD_CONSULTER")
        .requestMatchers(HttpMethod.GET, "/api/dashboard/series").hasAuthority("STATISTIQUES_CONSULTER")
        // Listes de choix utilisées par les formulaires de tous les modules.
        .requestMatchers(HttpMethod.GET,
                "/api/statuses", "/api/statuses/**",
                "/api/payment-categories", "/api/payment-categories/**",
                "/api/payment-status", "/api/payment-status/**",
                "/api/expense-categories", "/api/expense-categories/**",
                "/api/movement-types", "/api/movement-types/**",
                "/api/mouvement-reservations", "/api/mouvement-reservations/**")
                .hasAnyRole("SUPER_ADMIN", "ADMIN", "COMMERCIAL", "COMPTABLE")
        .requestMatchers(HttpMethod.GET, "/api/roles", "/api/roles/**").hasAuthority("PARAMETRES_CONSULTER")
        .requestMatchers("/api/roles", "/api/roles/**").hasRole("SUPER_ADMIN"));

        // 7. Règle générale de chaque module : GET = consulter, POST = créer,
        // PUT / PATCH = modifier, DELETE = supprimer
        MODULE_PATHS.forEach((module, paths) -> http.authorizeHttpRequests(authorize -> {
            String[] patterns = paths.stream().flatMap(path -> Stream.of(path, path + "/**")).toArray(String[]::new);
            METHOD_ACTIONS.forEach((method, action) -> authorize
                    .requestMatchers(method, patterns).hasAuthority(module.permission(action)));
        }));

        http
                .authorizeHttpRequests(authorize -> authorize
        // 8. Toute API non prévue ci-dessus reste fermée
        .requestMatchers("/api/**").hasRole("SUPER_ADMIN")

        // 9. Dernière règle
        .anyRequest().permitAll())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(activityLogFilter, JwtAuthenticationFilter.class);
        return http.build();
    }
}
