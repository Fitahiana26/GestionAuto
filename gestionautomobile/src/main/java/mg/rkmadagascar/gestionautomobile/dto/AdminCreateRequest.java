package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Données de création d'un administrateur")
public record AdminCreateRequest(
        @Schema(description = "Nom de famille (obligatoire)", example = "Rakoto") String name,
        @Schema(description = "Prénom", example = "Marie") String firstName,
        @Schema(description = "Adresse email, unique (obligatoire)", example = "admin@example.com") String email,
        @Schema(description = "Mot de passe (obligatoire)", example = "MotDePasse123!") String password,
        @Schema(description = "Numéro de téléphone", example = "034 00 000 00") String contact,
        @Schema(description = "Adresse postale") String address
) {
}
