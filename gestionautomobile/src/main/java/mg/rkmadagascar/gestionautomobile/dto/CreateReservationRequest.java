package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Demande de réservation d'un véhicule")
public record CreateReservationRequest(@Schema(description = "Identifiant du véhicule à réserver (obligatoire)", example = "b1f0c9a2-0000-0000-0000-000000000000") String carId) {
}
