package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "expence")
@Getter
@Setter
@Schema(description = "Dépense liée à un véhicule")
public class Expence {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "amount", precision = 15, scale = 2)
    @Schema(description = "Montant de la dépense", example = "150000")
    private java.math.BigDecimal amount;

    @Column(name = "expence_date")
    @Schema(description = "Date de la dépense", example = "2025-03-10")
    private LocalDate expenceDate;

    @Column(name = "description", length = 100)
    @Schema(description = "Description de la dépense", example = "Remplacement des plaquettes de frein")
    private String description;

    @Column(name = "noticed", length = 50)
    @Schema(description = "Remarque", example = "Garage Rakoto")
    private String noticed;

    @ManyToOne
    @JoinColumn(name = "id_car", nullable = false)
    @Schema(description = "Véhicule concerné")
    private Car car;

    @ManyToOne
    @JoinColumn(name = "id_expense_category", nullable = false)
    @Schema(description = "Catégorie de dépense")
    private ExpenseCategory expenseCategory;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
