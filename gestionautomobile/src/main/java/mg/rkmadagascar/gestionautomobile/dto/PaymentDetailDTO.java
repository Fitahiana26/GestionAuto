package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Détail des paiements d'une vente")
public record PaymentDetailDTO(
        @Schema(description = "Identifiant de la vente") String saleId,

        @Schema(description = "Identifiant du client") String clientId,
        @Schema(description = "Nom du client", example = "Rakoto") String clientName,
        @Schema(description = "Prénom du client", example = "Jean") String clientFirstName,
        @Schema(description = "Téléphone du client", example = "034 00 000 00") String clientContact,
        @Schema(description = "Adresse du client") String clientAddress,
        @Schema(description = "Email du client", example = "jean.rakoto@example.com") String clientEmail,

        @Schema(description = "Identifiant du véhicule") String carId,
        @Schema(description = "Nom du véhicule", example = "Toyota Corolla") String carName,
        @Schema(description = "Immatriculation du véhicule", example = "1234 TBA") String registrationNumber,

        @Schema(description = "Prix de vente", example = "25000000") BigDecimal sellingPrice,
        @Schema(description = "Total déjà payé", example = "20000000") BigDecimal totalPaid,
        @Schema(description = "Reste à payer", example = "5000000") BigDecimal remainingAmount,

        @Schema(description = "Date de la vente", example = "2025-03-10") LocalDate dateOfSale,
        @Schema(description = "Date d'échéance", example = "2025-06-30") LocalDate dueDate,

        @Schema(description = "Liste des paiements effectués") List<PaymentLineDTO> payments
) {
    @Schema(description = "Ligne de paiement")
    public record PaymentLineDTO(
            @Schema(description = "Identifiant du paiement") String paymentId,
            @Schema(description = "Montant", example = "5000000") BigDecimal montant,
            @Schema(description = "Date et heure du paiement", example = "2025-03-10T14:30:00") LocalDateTime datePayment,
            @Schema(description = "Référence du paiement") String referencePayment,
            @Schema(description = "Statut du paiement") String paymentStatus,
            @Schema(description = "Catégorie de paiement") String paymentCategory
    ) {}
}