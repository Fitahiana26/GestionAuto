package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SaleServiceTests {

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SaleService saleService;

    @Test
    void createsSaleForSelectedClient() {
        User client = new User();
        client.setId("client-1");
        Role clientRole = new Role();
        clientRole.setLibelle("CLIENT");
        client.setRole(clientRole);

        Status available = new Status();
        available.setId("ST001");
        available.setLibelle("Disponible");
        Car car = new Car();
        car.setId("car-1");
        car.setStatus(available);
        car.setPrice(new BigDecimal("10000000"));

        when(userRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(carRepository.findById("car-1")).thenReturn(Optional.of(car));
        when(saleRepository.existsByCarId("car-1")).thenReturn(false);
        when(saleRepository.nextIdNumber()).thenReturn(7L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDate dueDate = LocalDate.now().plusDays(7);
        Sale sale = saleService.creerVente("car-1", "client-1", dueDate);

        assertSame(client, sale.getUser());
        assertSame(car, sale.getCar());
        assertEquals(dueDate, sale.getDueDate());
        assertEquals("SAL007", sale.getId());
    }
}
