package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "faq")
@Getter
@Setter
@Schema(description = "Question fréquente")
public class Faq {

    @Id
    @Column(name = "id_faq", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur à la création", example = "b1f0c9a2-0000-0000-0000-000000000000")
    private String id;

    @Column(name = "question", columnDefinition = "TEXT")
    private String question;

    @Column(name = "reponse", columnDefinition = "TEXT")
    private String reponse;


    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
