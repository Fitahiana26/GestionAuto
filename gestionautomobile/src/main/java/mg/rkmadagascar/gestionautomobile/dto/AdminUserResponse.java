package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Compte vu par le Super Administrateur, avec son statut et ses permissions")
public record AdminUserResponse(
        String id,
        String name,
        String firstName,
        String email,
        String contact,
        String cin,
        String address,
        boolean actif,
        @Schema(description = "Rôle normalisé en majuscules", example = "COMMERCIAL") String role,
        List<String> permissions) {
}
