package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "users")
@Getter
@Setter
@Schema(description = "Utilisateur de l'application (administrateur ou client)")
public class User {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique généré par le service", example = "USR001")
    private String id;

    @Column(name = "name", length = 50)
    @Schema(description = "Nom de famille", example = "Rakoto")
    private String name;

    @Column(name = "first_name", length = 50)
    @Schema(description = "Prénom", example = "Jean")
    private String firstName;

    // Toujours stocké en minuscules (voir CredentialRules.normalizeEmail)
    @Column(name = "email", length = 50, unique = true)
    @Schema(description = "Adresse email (unique, stockée en minuscules)", example = "jean.rakoto@example.com")
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(name = "password", length = 100)
    @Schema(description = "Mot de passe (écriture seule, jamais retourné)", example = "MotDePasse123!")
    private String password;

    @Column(name = "contact", length = 50)
    @Schema(description = "Numéro de téléphone", example = "034 00 000 00")
    private String contact;

    @Column(name = "picture", length = 100)
    @Schema(description = "URL de la photo de profil")
    private String picture;

    @Column(name = "CIN", length = 50)
    @Schema(description = "Numéro de CIN", example = "101 234 567 890")
    private String cin;

    @Column(name = "address", length = 255)
    @Schema(description = "Adresse postale")
    private String address;


    @Column(name = "actif", nullable = false)
    @ColumnDefault("true")
    @Schema(description = "Un compte désactivé ne peut plus se connecter")
    private boolean actif = true;

    @ManyToOne
    @JoinColumn(name = "id_role", nullable = false)
    @Schema(description = "Rôle de l'utilisateur (SUPER_ADMIN, ADMIN, COMMERCIAL, COMPTABLE ou CLIENT)")
    private Role role;

    @JsonIgnore
    @OneToMany(mappedBy = "user")
    private List<Reservation> reservations = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "user")
    private List<StockMovement> stockMovements = new ArrayList<>();

        @JsonIgnore
    @OneToMany(mappedBy = "user")
    private List<Message> messages = new ArrayList<>();

    @PrePersist
    void validateId() {
        if (id == null || !id.matches("USR\\d+")) {
            throw new IllegalStateException(
                    "Un nouvel utilisateur doit avoir un identifiant USR généré par le service");
        }
    }
}
