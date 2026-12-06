package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Stream;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CarServiceTests {

    @Mock
    private CarRepository carRepository;

    @Mock
    private StatusRepository statusRepository;

    @InjectMocks
    private CarService carService;

    @Test
    void catalogListsOnlyCarsWithTheRequestedStatuses() {
        List<Car> allowedCars = List.of(
                carWithStatus("car-available", "ST001"),
                carWithStatus("car-transit", "ST004"),
                carWithStatus("car-repair", "ST008"),
                carWithStatus("car-pending-reservation", "ST009"));
        List<Car> excludedCars = List.of(
                carWithStatus("car-confirmed-reservation", "ST002"),
                carWithStatus("car-sold", "ST003"),
                carWithStatus("car-arrived", "ST005"),
                carWithStatus("car-cancelled", "ST006"),
                carWithStatus("car-archived", "ST007"));

        assertEquals(allowedCars, carService.filterForCatalog(
                Stream.concat(allowedCars.stream(), excludedCars.stream()).toList()));
    }

    private static Car carWithStatus(String id, String statusId) {
        Status status = new Status();
        status.setId(statusId);
        Car car = new Car();
        car.setId(id);
        car.setStatus(status);
        return car;
    }
}
