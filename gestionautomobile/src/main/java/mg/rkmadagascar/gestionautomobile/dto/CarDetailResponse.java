package mg.rkmadagascar.gestionautomobile.dto;

import java.util.List;

public record CarDetailResponse(
        String id,
        String nameCar,
        String model,
        Double price,
        String description,
        Integer years,
        String puissance,
        Integer mileage,
        String color,
        String consumption,
        Libelle brand,
        Libelle category,
        Libelle fuelType,
        Libelle status,
        List<String> photos) {
    public record Libelle(String id, String libelle) {
    }
}