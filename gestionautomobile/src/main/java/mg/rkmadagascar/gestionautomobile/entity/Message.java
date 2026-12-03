package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "message")
@Getter
@Setter
@Schema(description = "Message envoyé par un utilisateur")
public class Message {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "message", columnDefinition = "TEXT")
    @Schema(description = "Contenu du message", example = "Bonjour, cette voiture est-elle toujours disponible ?")
    private String message;

    @Column(name = "date")
    @Schema(description = "Date et heure d'envoi (renseignées automatiquement)", example = "2025-03-10T14:30:00")
    private LocalDateTime date;

    @ManyToOne
    @JoinColumn(name = "id_user", nullable = false)
    @Schema(description = "Utilisateur expéditeur")
    private User user;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (date == null) {
            date = LocalDateTime.now();
        }
    }
}