package mg.rkmadagascar.gestionautomobile.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Une action autorisée sur un module pour un utilisateur du personnel. */
@Entity
@Table(name = "user_permission")
@IdClass(UserPermission.Key.class)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserPermission {

    @Id
    @Column(name = "id_user", length = 50)
    private String userId;

    @Id
    @Column(name = "module", length = 50)
    private String module;

    @Id
    @Column(name = "action", length = 20)
    private String action;

    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {
        private String userId;
        private String module;
        private String action;
    }
}
