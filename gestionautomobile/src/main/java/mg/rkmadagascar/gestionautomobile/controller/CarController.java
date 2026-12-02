package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import mg.rkmadagascar.gestionautomobile.dto.CarSearchRequest;
import mg.rkmadagascar.gestionautomobile.service.StatusService;

import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarController {

    private final CarService service;
    private final StatusService statusService;

    @GetMapping
    public List<Car> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Car getById(@PathVariable String id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Car> create(@RequestBody Car entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @PutMapping("/{id}")
    public Car update(@PathVariable String id, @RequestBody Car entity) {
        return service.update(id, entity);
    }

    @PatchMapping("/{carId}/status")
    public Car updateStatus(
            @PathVariable("carId") String carId,
            @RequestParam("statusId") String statusId) {
        return service.updateStatus(carId, statusId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    

@GetMapping("/search")
public List<Car> searchCars(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String model,
        @RequestParam(required = false) String brandId,
        @RequestParam(required = false) String categoryId,
        @RequestParam(required = false) String fuelTypeId,
        @RequestParam(required = false) String statusId,
        @RequestParam(required = false) String color,
        @RequestParam(required = false) Integer minYear,
        @RequestParam(required = false) Integer maxYear,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) BigDecimal minMileage,
        @RequestParam(required = false) BigDecimal maxMileage
) {
    return service.searchCars(
            keyword, model, brandId, categoryId,
            fuelTypeId, statusId, color,
            minYear, maxYear, minPrice, maxPrice,
            minMileage, maxMileage
    );
}



@GetMapping("/top-5-best-selling")
public List<Car> getTop5BestSellingCars() {
    return service.getTop5BestSellingCars();
}

@GetMapping ("/recent")
public List<Car> getVoituresRecentes() {
    return service.getVoituresRecentes();
}

@GetMapping("/sort")
public List<Car> sortCars(
        @RequestParam(defaultValue = "recent") String sort) {
    return service.sortCars(sort);
}

}
