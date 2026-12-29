package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Création ou modification d'un compte par le Super Administrateur. En modification, un champ absent garde sa valeur.")
public record AdminUserRequest(
        @Schema(description = "Nom de famille", example = "Rakoto") String name,
        @Schema(description = "Prénom", example = "Jean") String firstName,
        @Schema(description = "Adresse email (unique)", example = "jean.rakoto@example.com") String email,
        @Schema(description = "Mot de passe, à la création seulement") String password,
        @Schema(description = "Numéro de téléphone", example = "034 00 000 00") String contact,
        @Schema(description = "Numéro de CIN") String cin,
        @Schema(description = "Adresse postale") String address,
        @Schema(description = "ADMIN, COMMERCIAL ou COMPTABLE", example = "COMMERCIAL") String role,
        @Schema(description = "Permissions accordées", example = "[\"VENTES_CONSULTER\"]") List<String> permissions) {
}
