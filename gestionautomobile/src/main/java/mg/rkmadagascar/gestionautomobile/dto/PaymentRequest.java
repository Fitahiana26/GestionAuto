package mg.rkmadagascar.gestionautomobile.dto;


import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Demande d'enregistrement d'un paiement")
public record PaymentRequest(
    @Schema(description = "Identifiant de la vente payée") String saleId,
    @Schema(description = "Montant payé", example = "5000000") BigDecimal montant,
    @Schema(description = "Date et heure du paiement", example = "2025-03-10T14:30:00") LocalDateTime datePayment,
    @Schema(description = "Référence du paiement", example = "REF-2025-001") String referencePayment,
    @Schema(description = "Identifiant de la catégorie de paiement") String paymentCategoryId,
    @Schema(description = "Identifiant de la réservation à confirmer après enregistrement de l'acompte")
    String reservationId
) {}
