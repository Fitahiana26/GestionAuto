package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Création / modification d'un utilisateur par un administrateur.
 * En modification, un champ absent (null) garde sa valeur actuelle ;
 * le mot de passe n'est changé que s'il est fourni.
 */
@Schema(description = "Création ou modification d'un utilisateur par un administrateur")
public record UserRequest(
        @Schema(description = "Nom de famille", example = "Rakoto") String name,
        @Schema(description = "Prénom", example = "Jean") String firstName,
        @Schema(description = "Adresse email (unique, stockée en minuscules)", example = "jean.rakoto@example.com") String email,
        @Schema(description = "Mot de passe (en modification, changé seulement s'il est fourni)", example = "MotDePasse123!") String password,
        @Schema(description = "Numéro de téléphone", example = "034 00 000 00") String contact,
        @Schema(description = "Numéro de CIN", example = "101 234 567 890") String cin,
        @Schema(description = "Adresse postale") String address,
        @Schema(description = "Identifiant du rôle (ADMIN ou CLIENT)") String roleId) {
}
