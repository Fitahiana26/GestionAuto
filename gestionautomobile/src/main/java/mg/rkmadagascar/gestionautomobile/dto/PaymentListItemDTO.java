package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentListItemDTO(
        String paymentId,
        String saleId,
        BigDecimal montant,
        LocalDateTime datePayment,
        String referencePayment,
        String paymentStatus,
        String paymentCategory,
        String justificatifUrl
) {
}
