package mg.rkmadagascar.gestionautomobile.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Trace d'une action. L'email et le rôle sont copiés : la trace reste lisible
 * même si le compte est modifié ou supprimé ensuite.
 */
@Entity
@Table(name = "activity_log")
@Getter
@Setter
public class ActivityLog {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "date_action", nullable = false)
    private LocalDateTime dateAction;

    @Column(name = "id_user", length = 50)
    private String userId;

    @Column(name = "user_email", length = 50)
    private String userEmail;

    @Column(name = "user_role", length = 50)
    private String userRole;

    @Column(name = "module", length = 50)
    private String module;

    @Column(name = "action", length = 20)
    private String action;

    @Column(name = "detail", length = 255)
    private String detail;

    /** Code HTTP de la réponse : 2xx réussi, 403 refusé... */
    @Column(name = "statut")
    private Integer statut;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (dateAction == null) {
            dateAction = LocalDateTime.now();
        }
    }
}
