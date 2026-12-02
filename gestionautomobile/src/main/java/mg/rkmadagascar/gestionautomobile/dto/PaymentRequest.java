package mg.rkmadagascar.gestionautomobile.dto;


import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentRequest(
    String saleId,
    BigDecimal montant,
    LocalDateTime datePayment,
    String referencePayment,
    String paymentCategoryId
) {}
