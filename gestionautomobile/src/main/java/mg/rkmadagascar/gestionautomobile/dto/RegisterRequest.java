package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Données d'inscription d'un client")
public record RegisterRequest(
        @Schema(description = "Nom de famille (obligatoire)", example = "Rakoto") String name,
        @Schema(description = "Prénom", example = "Jean") String firstName,
        @Schema(description = "Adresse email, unique (obligatoire)", example = "jean.rakoto@example.com") String email,
        @Schema(description = "Mot de passe (obligatoire)", example = "MotDePasse123!", format = "password") String password,
        @Schema(description = "Numéro de téléphone", example = "034 00 000 00") String contact,
        @Schema(description = "Numéro de CIN", example = "101 234 567 890") String cin,
        @Schema(description = "Adresse postale", example = "Lot II A 12, Antananarivo") String address) {}