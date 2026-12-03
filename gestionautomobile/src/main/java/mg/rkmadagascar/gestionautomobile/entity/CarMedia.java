package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "car_media")
@Getter
@Setter
@Schema(description = "Média (photo) rattaché à un véhicule")
public class CarMedia {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "url", length = 100)
    @Schema(description = "URL de l'image", example = "https://exemple.com/images/voiture.jpg")
    private String url;

    // Ressource visible par le public / les clients : pas de données internes de la voiture
    @JsonIgnoreProperties({"purchasePrice", "chassisNumber", "registrationNumber"})
    @ManyToOne
    @JoinColumn(name = "id_car", nullable = false)
    @Schema(description = "Véhicule auquel le média est rattaché (obligatoire)")
    private Car car;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
