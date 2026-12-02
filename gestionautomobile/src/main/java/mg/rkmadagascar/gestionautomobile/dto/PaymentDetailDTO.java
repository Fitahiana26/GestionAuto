package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PaymentDetailDTO(
        String saleId,

        String clientId,
        String clientName,
        String clientFirstName,
        String clientContact,
        String clientAddress,
        String clientEmail,

        String carId,
        String carName,
        String registrationNumber,

        BigDecimal sellingPrice,
        BigDecimal totalPaid,
        BigDecimal remainingAmount,

        LocalDate dateOfSale,
        LocalDate dueDate,

        List<PaymentLineDTO> payments
) {
    public record PaymentLineDTO(
            String paymentId,
            BigDecimal montant,
            LocalDateTime datePayment,
            String referencePayment,
            String paymentStatus,
            String paymentCategory
    ) {}
}