package mg.rkmadagascar.gestionautomobile.dto;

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
public record PublicCarResponse(
        String id,
        String nameCar,
        String model,
        String description,
        LocalDate dateAdded,
        Integer years,
        BigDecimal mileage,
        String color,
        String consumption,
        BigDecimal price,
        Brand brand,
        Category category,
        FuelType fuelType,
        Status status) {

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
