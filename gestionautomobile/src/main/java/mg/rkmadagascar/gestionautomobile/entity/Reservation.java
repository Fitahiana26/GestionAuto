package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "reservation")
@Getter
@Setter
@Schema(description = "Réservation d'un véhicule par un utilisateur")
public class Reservation {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "reservation_date")
    @Schema(description = "Date de la réservation", example = "2025-03-10")
    private LocalDate reservationDate;

    @Column(name = "expiration_date")
    @Schema(description = "Date d'expiration de la réservation", example = "2025-03-17")
    private LocalDate expirationDate;

    // Ressource visible par le public / les clients : pas de données internes de la voiture
    @JsonIgnoreProperties({"purchasePrice", "chassisNumber", "registrationNumber"})
    @ManyToOne
    @JoinColumn(name = "id_car", nullable = false)
    @Schema(description = "Véhicule réservé")
    private Car car;

    @ManyToOne
    @JoinColumn(name = "id_status", nullable = false)
    @Schema(description = "Statut de la réservation (en attente, confirmée, annulée)")
    private Status status;

    @ManyToOne
    @JoinColumn(name = "id_mvt_reservation", nullable = false)
    @Schema(description = "Mouvement associé à la réservation")
    private MouvementReservation mouvementReservation;

    @ManyToOne
    @JoinColumn(name = "id_user", nullable = false)
    @Schema(description = "Utilisateur ayant effectué la réservation")
    private User user;

    @PrePersist
    void validateId() {
        if (id == null || !id.matches("RES\\d+")) {
            throw new IllegalStateException(
                    "Une nouvelle réservation doit avoir un identifiant RES généré par le service");
        }
    }
}
