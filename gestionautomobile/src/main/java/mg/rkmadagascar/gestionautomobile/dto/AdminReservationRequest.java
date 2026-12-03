package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Demande de réservation créée par un administrateur pour un client")
public record AdminReservationRequest(
        @NotBlank
        @Schema(description = "Identifiant du véhicule", example = "car-uuid")
        String carId,
        @NotBlank
        @Schema(description = "Identifiant du client", example = "user-uuid")
        String clientId) {
}
