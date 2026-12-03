package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "stock_movement")
@Getter
@Setter
@Schema(description = "Mouvement d'entrée ou de sortie de stock d'un véhicule")
public class StockMovement {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "quantity")
    @Schema(description = "Quantité", example = "1")
    private Integer quantity;

    @Column(name = "movement_date")
    @Schema(description = "Date du mouvement", example = "2025-03-10")
    private LocalDate movementDate;

    @Column(name = "observation", length = 100)
    @Schema(description = "Observation", example = "Achat auprès d'un particulier")
    private String observation;

    @ManyToOne
    @JoinColumn(name = "id_car", nullable = false)
    @Schema(description = "Véhicule concerné")
    private Car car;

    @ManyToOne
    @JoinColumn(name = "id_user", nullable = false)
    @Schema(description = "Utilisateur ayant enregistré le mouvement")
    private User user;

    @ManyToOne
    @JoinColumn(name = "id_movement_type", nullable = false)
    @Schema(description = "Type de mouvement (entrée ou sortie)")
    private MovementType movementType;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
