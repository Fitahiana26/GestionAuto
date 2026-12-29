package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Réponse d'authentification contenant le token JWT et l'utilisateur")
public record AuthResponse(
        @Schema(description = "Token JWT à envoyer dans Authorization: Bearer <token>") String accessToken,
        @Schema(description = "Type de token", example = "Bearer") String tokenType,
        @Schema(description = "Durée de validité du token en secondes", example = "900") long expiresIn,
        @Schema(description = "Utilisateur authentifié") AuthUser user) {

    @Schema(description = "Utilisateur authentifié")
    public record AuthUser(
            String id,
            String name,
            String firstName,
            String email,
            String contact,
            String address,
            RoleInfo role,
            @Schema(description = "Permissions effectives", example = "[\"VENTES_CONSULTER\"]") List<String> permissions) {}

    @Schema(description = "Rôle de l'utilisateur (SUPER_ADMIN, ADMIN, COMMERCIAL, COMPTABLE ou CLIENT)")
    public record RoleInfo(String id, String libelle) {}
}
