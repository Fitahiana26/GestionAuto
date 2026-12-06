package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "noticed")
@Getter
@Setter
@Schema(description = "Remarque")
public class Noticed {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur à la création", example = "b1f0c9a2-0000-0000-0000-000000000000")
    private String id;

    @Column(name = "libelle", length = 150)
    private String libelle;

    @ManyToOne
    @JoinColumn(name = "id_car", nullable = false)
    private Car car;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
