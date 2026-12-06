package mg.rkmadagascar.gestionautomobile.config;

import jakarta.servlet.http.HttpServletResponse;
import mg.rkmadagascar.gestionautomobile.service.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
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

        // 1. Règles les plus spécifiques d'abord
        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
        .requestMatchers("/api/auth/**").permitAll()
        .requestMatchers("/api/admin/**").hasRole("ADMIN")

        // 2. Catalogue public (lecture seule)
        .requestMatchers(HttpMethod.GET,
                "/api/cars", "/api/cars/**",
                "/api/brands", "/api/brands/**",
                "/api/categories", "/api/categories/**",
                "/api/faqs", "/api/faqs/**",
                "/api/fuel-types", "/api/fuel-types/**",
                "/api/car-medias", "/api/car-medias/**",
                "/api/medias", "/api/medias/**").permitAll()

        // 3. Messages : clients uniquement
        .requestMatchers(HttpMethod.POST, "/api/messages").hasRole("CLIENT")

        // 4. Réservations
        // Listes globales (toutes les réservations de tous les clients) : admin uniquement.
        // Doit rester AVANT la règle GET /api/reservations/** ouverte aux clients.
        .requestMatchers(HttpMethod.GET,
                "/api/reservations/non-confirmees",
                "/api/reservations/confirmees").hasRole("ADMIN")
        .requestMatchers(HttpMethod.GET, "/api/reservations", "/api/reservations/**")
                .hasAnyRole("CLIENT", "ADMIN")
        .requestMatchers(HttpMethod.POST, "/api/reservations")
                .hasAnyRole("CLIENT", "ADMIN")
        .requestMatchers("/api/reservations", "/api/reservations/**").hasRole("ADMIN")

        // 5. Tout le reste de l'API : admin
        .requestMatchers("/api/**").hasRole("ADMIN")

        // 6. Dernière règle
        .anyRequest().permitAll())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
