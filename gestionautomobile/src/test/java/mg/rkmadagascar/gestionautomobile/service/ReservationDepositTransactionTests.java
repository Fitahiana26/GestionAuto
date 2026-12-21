package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import mg.rkmadagascar.gestionautomobile.dto.ReservationDepositRequest;
import mg.rkmadagascar.gestionautomobile.entity.Brand;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Category;
import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.entity.PaymentCategory;
import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.BrandRepository;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.CategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.FuelTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.MouvementReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentCategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.ReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

/**
 * Pas de @Transactional sur la classe : chaque appel au service a sa propre transaction,
 * comme en production, pour vérifier que la vente est bien annulée avec le paiement.
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservationDepositTransactionTests {

    @Autowired private PaymentService paymentService;
    @Autowired private SaleRepository saleRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private CarRepository carRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private StatusRepository statusRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private FuelTypeRepository fuelTypeRepository;
    @Autowired private MouvementReservationRepository mouvementReservationRepository;
    @Autowired private PaymentCategoryRepository paymentCategoryRepository;

    @Test
    void refusedDepositDoesNotLeaveASale() {
        // Réservation expirée : la confirmation échoue après la création de la vente.
        Reservation reservation = reservation(LocalDate.now().minusDays(1));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("300")), null));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(saleRepository.findFirstByCarIdAndUserId(
                reservation.getCar().getId(), reservation.getUser().getId()).isEmpty());
        assertEquals("ST001", carRepository.findById(reservation.getCar().getId()).orElseThrow().getStatus().getId());
    }

    @Test
    void invalidAmountDoesNotLeaveASale() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));

        // Montant supérieur au prix de vente : refusé par l'enregistrement du paiement.
        assertThrows(ResponseStatusException.class,
                () -> paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("5000")), null));

        assertTrue(saleRepository.findFirstByCarIdAndUserId(
                reservation.getCar().getId(), reservation.getUser().getId()).isEmpty());
    }

    @Test
    void acceptedDepositCreatesSaleAndPaymentTogether() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));

        Payment payment = paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("300")), null);

        Sale sale = saleRepository.findFirstByCarIdAndUserId(
                reservation.getCar().getId(), reservation.getUser().getId()).orElseThrow();
        assertEquals(sale.getId(), payment.getSale().getId());
        assertTrue(paymentRepository.existsBySaleId(sale.getId()));
        assertEquals(0, new BigDecimal("700").compareTo(sale.getRemainingAmount()));
        assertEquals("ST002", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus().getId());
        assertEquals("ST002", carRepository.findById(reservation.getCar().getId()).orElseThrow().getStatus().getId());
    }

    // ---------- Outils ----------

    private ReservationDepositRequest request(Reservation reservation, BigDecimal amount) {
        PaymentCategory cash = new PaymentCategory();
        cash.setPaymentCategory("Espèces");
        cash = paymentCategoryRepository.save(cash);
        return new ReservationDepositRequest(reservation.getId(), new BigDecimal("1000"),
                LocalDate.now().plusDays(30), amount, null, "REF-TEST", cash.getId());
    }

    private Reservation reservation(LocalDate expirationDate) {
        status("ST002");
        MouvementReservation movement = new MouvementReservation();
        movement.setId(String.format("MR%03d", mouvementReservationRepository.nextIdNumber()));
        movement.setTypeMvt("CREATION");

        Reservation reservation = new Reservation();
        reservation.setId(String.format("RES%03d", reservationRepository.nextIdNumber()));
        reservation.setReservationDate(expirationDate.minusDays(Reservation.VALIDITY_DAYS));
        reservation.setExpirationDate(expirationDate);
        reservation.setCar(car());
        reservation.setUser(client());
        reservation.setStatus(status("ST009"));
        reservation.setMouvementReservation(mouvementReservationRepository.save(movement));
        return reservationRepository.save(reservation);
    }

    private User client() {
        Role role = roleRepository.findByLibelleIgnoreCase("CLIENT").orElseGet(() -> {
            Role created = new Role();
            created.setLibelle("CLIENT");
            return roleRepository.save(created);
        });
        User user = new User();
        user.setId(String.format("USR%03d", userRepository.nextIdNumber()));
        user.setName("Client");
        user.setEmail("dep-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test");
        user.setRole(role);
        return userRepository.save(user);
    }

    private Status status(String id) {
        return statusRepository.findById(id).orElseGet(() -> {
            Status status = new Status();
            status.setId(id);
            status.setLibelle(id);
            return statusRepository.save(status);
        });
    }

    private Car car() {
        Brand brand = new Brand();
        brand.setLibelle("Hyundai");
        Category category = new Category();
        category.setLibelle("Citadine");
        FuelType fuelType = new FuelType();
        fuelType.setLibelle("Essence");

        Car car = new Car();
        car.setNameCar("i10");
        car.setModel("i10");
        car.setDateAdded(LocalDate.now());
        car.setPrice(new BigDecimal("1000"));
        car.setPurchasePrice(new BigDecimal("800"));
        car.setChassisNumber("CH-DEP-" + UUID.randomUUID().toString().substring(0, 8));
        car.setRegistrationNumber("5678 TAA");
        car.setBrand(brandRepository.save(brand));
        car.setCategory(categoryRepository.save(category));
        car.setFuelType(fuelTypeRepository.save(fuelType));
        car.setStatus(status("ST001"));
        return carRepository.save(car);
    }
}
