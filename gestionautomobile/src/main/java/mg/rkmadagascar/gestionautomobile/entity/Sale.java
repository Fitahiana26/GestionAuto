package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sale")
@Getter
@Setter
@Schema(description = "Vente d'un véhicule à un client")
public class Sale {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "due_date")
    @Schema(description = "Date d'échéance du paiement", example = "2025-06-30")
    private LocalDate dueDate;

    @Column(name ="remaining_amount")
    @Schema(description = "Montant restant à payer", example = "5000000")
    private BigDecimal remainingAmount;
    
    @Column(name = "selling_price", precision = 15, scale = 2)
    @Schema(description = "Prix de vente", example = "25000000")
    private BigDecimal sellingPrice;

    @Column(name = "date_of_sale")
    @Schema(description = "Date de la vente", example = "2025-03-10")
    private LocalDate dateOfSale;

    @ManyToOne
    @JoinColumn(name = "id_car", nullable = false)
    @Schema(description = "Véhicule vendu")
    private Car car;


    @ManyToOne
    @JoinColumn(name = "id_user", nullable = false)
    @Schema(description = "Client acheteur")
    private User user;

    @Column(name = "cancelled_at")
    @Schema(description = "Date d'annulation : le client a renoncé après un acompte, qui reste acquis", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime cancelledAt;

    @Column(name = "cancel_reason", length = 255)
    @Schema(description = "Motif de l'annulation", accessMode = Schema.AccessMode.READ_ONLY)
    private String cancelReason;

    @Column(name = "cancelled_by", length = 50)
    @Schema(description = "Email de l'administrateur qui a annulé", accessMode = Schema.AccessMode.READ_ONLY)
    private String cancelledBy;

    @JsonIgnore
    @OneToMany(mappedBy = "sale")
    private List<Payment> payments = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "sale")
    private List<Document> documents = new ArrayList<>();


    @PrePersist
    void validateId() {
        if (id == null || !id.matches("SAL\\d+")) {
            throw new IllegalStateException("Une nouvelle vente doit avoir un identifiant SAL généré par le service");
        }
    }
}
