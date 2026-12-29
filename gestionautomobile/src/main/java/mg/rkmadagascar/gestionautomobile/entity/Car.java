package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import mg.rkmadagascar.gestionautomobile.service.PurchasePriceSerializer;
import tools.jackson.databind.annotation.JsonSerialize;

@Entity
@Table(name = "car")
@Getter
@Setter
@Schema(description = "Véhicule du catalogue")
public class Car {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "model", length = 50)
    @Schema(description = "Modèle", example = "Corolla")
    private String model;

    @Column(name = "description", length = 50)
    @Schema(description = "Description courte", example = "Berline économique")
    private String description;

    @Column(name = "date_added")
    @Schema(description = "Date d'ajout au catalogue", example = "2025-01-15")
    private LocalDate dateAdded;

    @Column(name = "purchase_price", precision = 15, scale = 2)
    @Schema(description = "Prix d'achat (null si l'utilisateur n'est pas SUPER_ADMIN)", example = "18000000")
    @JsonSerialize(using = PurchasePriceSerializer.class)
    private BigDecimal purchasePrice;

    @Column(name = "name_car", length = 50)
    @Schema(description = "Nom du véhicule", example = "Toyota Corolla")
    private String nameCar;

    @Column(name = "years")
    @Schema(description = "Année de mise en circulation", example = "2019")
    private Integer years;

    @Column(name = "puissance", length = 50)
    private String puissance;

    @Column(name = "mileage", precision = 15, scale = 2)
    @Schema(description = "Kilométrage", example = "85000")
    private BigDecimal mileage;

    @Column(name = "color", length = 50)
    @Schema(description = "Couleur", example = "Gris")
    private String color;

    @Column(name = "chassis_number", length = 50)
    @Schema(description = "Numéro de châssis (unique)", example = "JT2AE00000000")
    private String chassisNumber;

    @Column(name = "consumption", length = 50)
    @Schema(description = "Consommation de carburant", example = "6 L/100km")
    private String consumption;

    @Column(name = "price", precision = 15, scale = 2)
    @Schema(description = "Prix de vente", example = "25000000")
    private BigDecimal price;

    @ManyToOne
    @JoinColumn(name = "id_category", nullable = false)
    @Schema(description = "Catégorie du véhicule (obligatoire)")
    private Category category;

    @ManyToOne
    @JoinColumn(name = "id_fuel_type", nullable = false)
    @Schema(description = "Type de carburant (obligatoire)")
    private FuelType fuelType;

    @ManyToOne
    @JoinColumn(name = "id_brand", nullable = false)
    @Schema(description = "Marque (obligatoire)")
    private Brand brand;

    @ManyToOne
    @JoinColumn(name = "id_status", nullable = false)
    @Schema(description = "Statut du véhicule (obligatoire)")
    private Status status;

    @JsonIgnore
    @OneToMany(mappedBy = "car")
    private List<Sale> sales = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "car")
    private List<Noticed> noticeds = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "car")
    private List<CarMedia> carMedias = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "car")
    private List<Reservation> reservations = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "car")
    private List<StockMovement> stockMovements = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "car")
    private List<Expence> expences = new ArrayList<>();

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
