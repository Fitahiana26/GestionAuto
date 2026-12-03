package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Identifiants de connexion")
public record LoginRequest(
        @Schema(description = "Adresse email du compte", example = "client@example.com") String email,
        @Schema(description = "Mot de passe", example = "MotDePasse123!", format = "password") String password) {}