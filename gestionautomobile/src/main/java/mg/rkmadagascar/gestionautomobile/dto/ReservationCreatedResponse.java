package mg.rkmadagascar.gestionautomobile.dto;

import java.time.LocalDate;

public record ReservationCreatedResponse(
        String id,
        String carId,
        String statusId,
        String statusLabel,
        LocalDate reservationDate) {
}
