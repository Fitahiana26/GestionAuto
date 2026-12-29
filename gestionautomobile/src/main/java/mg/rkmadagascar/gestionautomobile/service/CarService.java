package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.entity.Status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CarService {

    private static final Set<String> CATALOG_STATUS_IDS = Set.of("ST001", "ST004", "ST008", "ST009");

    private final CarRepository carRepository;
    private final StatusRepository statusRepository;

    @Transactional(readOnly = true)
    public List<Car> filterForCatalog(List<Car> cars) {
        return cars.stream()
                .filter(car -> car.getStatus() != null
                        && CATALOG_STATUS_IDS.contains(car.getStatus().getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Car> findAll() {
        return carRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Car findById(String id) {
        return carRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Car introuvable : " + id));
    }

    @Transactional
    public Car create(Car entity) {
        entity.setId(null);
        return carRepository.save(entity);
    }

    @Transactional
    public Car update(String id, Car entity) {
        Car existing = findById(id);
        if (!SecurityUtils.isSuperAdmin()) {
            // L'utilisateur ne voit pas le prix d'achat : sa valeur absente ne doit pas l'effacer.
            entity.setPurchasePrice(existing.getPurchasePrice());
        }
        entity.setId(id);
        return carRepository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        carRepository.deleteById(id);
    }

    @Transactional
public Car updateStatus(String carId, String statusId) {

    Car car = findById(carId);

    Status status = statusRepository.findById(statusId)
            .orElseThrow(() ->
                    new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Statut introuvable : " + statusId
                    ));

    car.setStatus(status);

    return carRepository.save(car);
}

    @Transactional
    public Car updatePower(String carId, String puissance) {
        Car car = findById(carId);
        car.setPuissance(puissance == null || puissance.isBlank() ? null : puissance.trim());
        return carRepository.save(car);
    }


public List<Car> searchCars(
        String keyword,
        String model,
        String brandId,
        String categoryId,
        String fuelTypeId,
        String statusId,
        String color,
        Integer minYear,
        Integer maxYear,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        BigDecimal minMileage,
        BigDecimal maxMileage
) {
    return carRepository.searchCars(
            valueOrEmpty(keyword),
            valueOrEmpty(model),
            valueOrEmpty(brandId),
            valueOrEmpty(categoryId),
            valueOrEmpty(fuelTypeId),
            valueOrEmpty(statusId),
            valueOrEmpty(color),
            minYear,
            maxYear,
            minPrice,
            maxPrice,
            minMileage,
            maxMileage
    );
}

private String valueOrEmpty(String value) {
    return value == null ? "" : value.trim();
}

public List<Car> getVoituresRecentes() {
        return carRepository.findAllByOrderByDateAddedDesc();
    }
    
public List<Car> getTop5BestSellingCars() {
    return carRepository.findTop5BestSellingCars();
}

@Transactional(readOnly = true)
public List<Car> sortCars(String sort) {
    if (sort == null || sort.isBlank()) {
        return carRepository.findAll();
    }

    return switch (sort.trim().toLowerCase()) {
        case "recent" -> carRepository.findAllByOrderByDateAddedDesc();
        case "bestselling" -> carRepository.findAllBestSellingFirst();
        case "lowmileage" -> carRepository.findAllByOrderByMileageAsc();
        default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tri invalide. Valeurs possibles : recent, bestselling, lowMileage"
        );
    };
}



}
