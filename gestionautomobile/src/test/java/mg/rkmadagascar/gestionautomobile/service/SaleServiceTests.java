package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import org.springframework.web.server.ResponseStatusException;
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

    @Mock
    private DocumentRepository documentRepository;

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
        when(carRepository.findByIdForUpdate("car-1")).thenReturn(Optional.of(car));
        when(saleRepository.findByCarIdAndCancelledAtIsNull("car-1")).thenReturn(List.of());
        when(saleRepository.nextIdNumber()).thenReturn(7L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDate dueDate = LocalDate.now().plusDays(7);
        Sale sale = saleService.creerVente("car-1", "client-1", dueDate);

        assertSame(client, sale.getUser());
        assertSame(car, sale.getCar());
        assertEquals(dueDate, sale.getDueDate());
        assertEquals("SAL007", sale.getId());
    }

    private static User client(String id) {
        User client = new User();
        client.setId(id);
        Role clientRole = new Role();
        clientRole.setLibelle("CLIENT");
        client.setRole(clientRole);
        return client;
    }

    private static Car reservedCar(String id) {
        Status reserved = new Status();
        reserved.setId("ST002");
        reserved.setLibelle("Reservation confirmee");
        Car car = new Car();
        car.setId(id);
        car.setStatus(reserved);
        car.setPrice(new BigDecimal("22500000"));
        return car;
    }

    @Test
    void replacesAnotherClientsUnpaidDraftSale() {
        Car car = reservedCar("CAR008");
        Sale draft = new Sale();
        draft.setId("SAL002");
        when(userRepository.findById("USR007")).thenReturn(Optional.of(client("USR007")));
        when(carRepository.findByIdForUpdate("CAR008")).thenReturn(Optional.of(car));
        when(saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull("CAR008", "USR007")).thenReturn(Optional.empty());
        when(saleRepository.findByCarIdAndCancelledAtIsNull("CAR008")).thenReturn(List.of(draft));
        when(paymentRepository.existsBySaleId("SAL002")).thenReturn(false);
        when(documentRepository.findAllBySaleId("SAL002")).thenReturn(List.of());
        when(saleRepository.nextIdNumber()).thenReturn(9L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Sale sale = saleService.creerVente("CAR008", "USR007", LocalDate.now().plusDays(30));

        verify(saleRepository).delete(draft);
        assertEquals("SAL009", sale.getId());
    }

    @Test
    void refusesSaleWhenAnotherClientAlreadyPaidDeposit() {
        Sale paid = new Sale();
        paid.setId("SAL005");
        when(userRepository.findById("USR007")).thenReturn(Optional.of(client("USR007")));
        when(carRepository.findByIdForUpdate("CAR007")).thenReturn(Optional.of(reservedCar("CAR007")));
        when(saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull("CAR007", "USR007")).thenReturn(Optional.empty());
        when(saleRepository.findByCarIdAndCancelledAtIsNull("CAR007")).thenReturn(List.of(paid));
        when(paymentRepository.existsBySaleId("SAL005")).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> saleService.creerVente("CAR007", "USR007", LocalDate.now().plusDays(30)));
        assertEquals(409, error.getStatusCode().value());
        verify(saleRepository, never()).delete(any());
    }
}
