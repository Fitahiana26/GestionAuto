package mg.rkmadagascar.gestionautomobile.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI gestionAutomobileOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Gestion Automobile API")
                        .version("1.0.0")
                        .description("""
                                API REST de gestion automobile : catalogue de véhicules, \
                                réservations, ventes, paiements, dépenses, mouvements de stock, \
                                documents et factures.

                                Authentification par JWT : obtenez un token via `POST /api/auth/login`, \
                                puis cliquez sur « Authorize » et saisissez le token (sans le préfixe `Bearer`). \
                                Les rôles disponibles sont ADMIN et CLIENT."""))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                                .name(BEARER_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token JWT retourné par /api/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
