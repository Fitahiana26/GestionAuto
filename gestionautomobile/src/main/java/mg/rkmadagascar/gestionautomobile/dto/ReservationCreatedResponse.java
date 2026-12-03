package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "Réservation créée")
public record ReservationCreatedResponse(
        @Schema(description = "Identifiant de la réservation") String id,
        @Schema(description = "Identifiant du véhicule réservé") String carId,
        @Schema(description = "Identifiant du statut") String statusId,
        @Schema(description = "Libellé du statut", example = "En attente") String statusLabel,
        @Schema(description = "Date de la réservation", example = "2025-03-10") LocalDate reservationDate) {
}
