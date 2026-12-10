package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Acompte d'une réservation : la vente est créée avec le paiement, jamais sans lui")
public record ReservationDepositRequest(
    @Schema(description = "Identifiant de la réservation à confirmer") String reservationId,
    @Schema(description = "Prix de vente, par défaut le prix de la voiture", example = "25000000") BigDecimal sellingPrice,
    @Schema(description = "Date limite du paiement du solde", example = "2027-01-08") LocalDate dueDate,
    @Schema(description = "Montant de l'acompte", example = "5000000") BigDecimal montant,
    @Schema(description = "Date et heure du paiement", example = "2026-12-09T14:30:00") LocalDateTime datePayment,
    @Schema(description = "Référence du paiement", example = "REF-2026-001") String referencePayment,
    @Schema(description = "Identifiant de la catégorie de paiement") String paymentCategoryId
) {}
