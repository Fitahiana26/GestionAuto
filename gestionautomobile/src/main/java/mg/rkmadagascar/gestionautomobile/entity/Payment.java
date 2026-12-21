package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "payment")
@Getter
@Setter
@Schema(description = "Paiement effectué sur une vente")
public class Payment {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "montant", precision = 15, scale = 2)
    @Schema(description = "Montant payé", example = "5000000")
    private BigDecimal montant;

    @Column(name = "date_payement")
    @Schema(description = "Date et heure du paiement", example = "2025-03-10T14:30:00")
    private LocalDateTime datePayment;

    @Column(name = "reference_payemnt", length = 50)
    @Schema(description = "Référence du paiement", example = "REF-2025-001")
    private String referencePayment;

    @Column(name = "justificatif_url", length = 255)
    @Schema(description = "Chemin du justificatif (capture, reçu...)", example = "/uploads/payments/3f2a.jpg")
    private String justificatifUrl;

    @ManyToOne
    @JoinColumn(name = "id_sale", nullable = false)
    @Schema(description = "Vente concernée")
    private Sale sale;

    @ManyToOne
    @JoinColumn(name = "id_payment_status", nullable = false)
    @Schema(description = "Statut du paiement")
    private PaymentStatus paymentStatus;

    @ManyToOne
    @JoinColumn(name = "id_payment_category", nullable = false)
    @Schema(description = "Catégorie (mode) de paiement")
    private PaymentCategory paymentCategory;

    @PrePersist
    void validateId() {
        if (id == null || !id.matches("PAY\\d+")) {
            throw new IllegalStateException("Un nouveau paiement doit avoir un identifiant PAY généré par le service");
        }
    }
}
