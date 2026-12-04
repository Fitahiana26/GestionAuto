package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "entreprise")
@Getter
@Setter
@Schema(description = "Informations de l'entreprise vendeuse")
public class Entreprise {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "nif", length = 50)
    private String nif;

    @Column(name = "stat", length = 50)
    private String stat;

    @Column(name = "logo", columnDefinition = "TEXT")
    private String logo;

    @Column(name = "address", length = 255)
    private String address;
}
