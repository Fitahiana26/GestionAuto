package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "mouvement_reservation")
@Getter
@Setter
@Schema(description = "Mouvement de réservation")
public class MouvementReservation {

    @Id
    @Column(name = "id_mvt_reservation", length = 50)
    @Schema(description = "Identifiant unique généré par le service", example = "MR001")
    private String id;

    @Column(name = "type_mvt", length = 50)
    private String typeMvt;

    @JsonIgnore
    @OneToMany(mappedBy = "mouvementReservation")
    private List<Reservation> reservations = new ArrayList<>();

    @PrePersist
    void validateId() {
        if (id == null || !id.matches("MR\\d+")) {
            throw new IllegalStateException(
                    "Un nouveau mouvement de réservation doit avoir un identifiant MR généré par le service");
        }
    }
}
