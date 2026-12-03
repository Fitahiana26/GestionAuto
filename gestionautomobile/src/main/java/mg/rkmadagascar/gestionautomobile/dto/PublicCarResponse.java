package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import mg.rkmadagascar.gestionautomobile.entity.Brand;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Category;
import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.entity.Status;

/**
 * Voiture telle que le catalogue public la montre.
 * Volontairement SANS prix d'achat, numéro de châssis ni immatriculation :
 * ces données restent réservées aux administrateurs (/api/admin/cars).
 */
@Schema(description = "Véhicule tel que le catalogue public le montre (sans prix d'achat, châssis ni immatriculation)")
public record PublicCarResponse(
        @Schema(description = "Identifiant du véhicule") String id,
        @Schema(description = "Nom du véhicule", example = "Toyota Corolla") String nameCar,
        @Schema(description = "Modèle", example = "Corolla") String model,
        @Schema(description = "Description courte") String description,
        @Schema(description = "Date d'ajout au catalogue", example = "2025-01-15") LocalDate dateAdded,
        @Schema(description = "Année de mise en circulation", example = "2019") Integer years,
        @Schema(description = "Kilométrage", example = "85000") BigDecimal mileage,
        @Schema(description = "Couleur", example = "Gris") String color,
        @Schema(description = "Consommation", example = "6 L/100km") String consumption,
        @Schema(description = "Prix de vente", example = "25000000") BigDecimal price,
        @Schema(description = "Marque") Brand brand,
        @Schema(description = "Catégorie") Category category,
        @Schema(description = "Type de carburant") FuelType fuelType,
        @Schema(description = "Statut") Status status) {

    public static PublicCarResponse from(Car car) {
        return new PublicCarResponse(
                car.getId(),
                car.getNameCar(),
                car.getModel(),
                car.getDescription(),
                car.getDateAdded(),
                car.getYears(),
                car.getMileage(),
                car.getColor(),
                car.getConsumption(),
                car.getPrice(),
                car.getBrand(),
                car.getCategory(),
                car.getFuelType(),
                car.getStatus());
    }
}
