package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import mg.rkmadagascar.gestionautomobile.dto.PaymentRequest;
import mg.rkmadagascar.gestionautomobile.dto.ReservationDepositRequest;
import mg.rkmadagascar.gestionautomobile.entity.Brand;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Category;
import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import mg.rkmadagascar.gestionautomobile.entity.MovementType;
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
import mg.rkmadagascar.gestionautomobile.repository.MovementTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentCategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentProofRepository;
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
import org.springframework.mock.web.MockMultipartFile;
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
    @Autowired private ReservationService reservationService;
    @Autowired private SaleService saleService;
    @Autowired private PaymentProofRepository proofRepository;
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
    @Autowired private MovementTypeRepository movementTypeRepository;
    @Autowired private MouvementReservationRepository mouvementReservationRepository;
    @Autowired private PaymentCategoryRepository paymentCategoryRepository;

    @Test
    void refusedDepositDoesNotLeaveASale() {
        // Réservation expirée : la confirmation échoue après la création de la vente.
        Reservation reservation = reservation(LocalDate.now().minusDays(1));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("300")), null));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull(
                reservation.getCar().getId(), reservation.getUser().getId()).isEmpty());
        assertEquals("ST001", carRepository.findById(reservation.getCar().getId()).orElseThrow().getStatus().getId());
    }

    @Test
    void invalidAmountDoesNotLeaveASale() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));

        // Montant supérieur au prix de vente : refusé par l'enregistrement du paiement.
        assertThrows(ResponseStatusException.class,
                () -> paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("5000")), null));

        assertTrue(saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull(
                reservation.getCar().getId(), reservation.getUser().getId()).isEmpty());
    }

    @Test
    void acceptedDepositCreatesSaleAndPaymentTogether() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));

        Payment payment = paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("300")), null);

        Sale sale = saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull(
                reservation.getCar().getId(), reservation.getUser().getId()).orElseThrow();
        assertEquals(sale.getId(), payment.getSale().getId());
        assertTrue(paymentRepository.existsBySaleId(sale.getId()));
        assertEquals(0, new BigDecimal("700").compareTo(sale.getRemainingAmount()));
        assertEquals("ST002", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus().getId());
        assertEquals("ST002", carRepository.findById(reservation.getCar().getId()).orElseThrow().getStatus().getId());
    }

    @Test
    void onlyPartiallyPaidReservationsAreDeposits() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));
        assertFalse(isDeposit(reservation));

        Payment deposit = paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("300")), null);
        assertTrue(isDeposit(reservation));
        assertEquals("PARTIEL", deposit.getPaymentStatus().getLibelle().toUpperCase());

        // Ancienne vente sans reste enregistré : le reste se déduit des paiements.
        Sale sale = saleRepository.findById(deposit.getSale().getId()).orElseThrow();
        sale.setRemainingAmount(null);
        sale.setDueDate(LocalDate.now().minusDays(1));
        saleRepository.save(sale);
        assertTrue(isDeposit(reservation));
        assertTrue(isLate(sale));
        assertEquals(0, new BigDecimal("700")
                .compareTo(paymentService.getDetailPaiementVente(sale.getId()).remainingAmount()));

        // Un second paiement qui ne solde pas la vente : elle reste un acompte.
        paymentService.enregistrerPaiement(new PaymentRequest(sale.getId(), new BigDecimal("200"), null,
                "REF-SUITE", deposit.getPaymentCategory().getId(), null), null);
        assertTrue(isDeposit(reservation));

        paymentService.enregistrerPaiement(new PaymentRequest(sale.getId(), new BigDecimal("500"), null,
                "REF-SOLDE", deposit.getPaymentCategory().getId(), null), null);
        assertFalse(isDeposit(reservation));
        assertFalse(isUnpaid(reservation));
        assertFalse(isLate(sale));
        assertTrue(saleRepository.existsById(sale.getId()));
        assertEquals("ST003", carRepository.findById(reservation.getCar().getId()).orElseThrow().getStatus().getId());

        sale = saleRepository.findById(sale.getId()).orElseThrow();
        sale.setRemainingAmount(null);
        saleRepository.save(sale);
        assertFalse(isDeposit(reservation));
        assertFalse(isLate(sale));
    }

    @Test
    void fullPaymentAtOnceIsNeverADeposit() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));
        paymentService.enregistrerAcompteAvecVente(request(reservation, new BigDecimal("1000")), null);
        assertFalse(isDeposit(reservation));
        assertFalse(isUnpaid(reservation));
    }

    @Test
    void confirmedReservationWithoutPaymentIsReportedAndCannotBeCreatedByHand() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));
        reservation.setStatus(status("ST002"));
        assertThrows(ResponseStatusException.class,
                () -> reservationService.update(reservation.getId(), reservation));

        reservationRepository.save(reservation); // ancienne donnée
        assertFalse(isDeposit(reservation));
        assertTrue(isUnpaid(reservation));
    }

    @Test
    void twoClientsCannotDepositForTheSameCarAtTheSameTime() throws Exception {
        for (int i = 0; i < 5; i++) {
            Reservation first = reservation(LocalDate.now().plusDays(7));
            Reservation second = reservation(LocalDate.now().plusDays(7));
            second.setCar(first.getCar());
            reservationRepository.save(second);
            assertEquals(1, depositTogether(first, second));
            // Le même acompte envoyé deux fois n'est compté qu'une fois
            Reservation twice = reservation(LocalDate.now().plusDays(7));
            assertEquals(1, depositTogether(twice, twice));
        }
    }

    @Test
    void clientWhoGivesUpAfterTheDueDateLosesTheDepositAndTheCarIsFreed() {
        Reservation reservation = reservation(LocalDate.now().plusDays(7));
        Reservation waiting = reservation(LocalDate.now().plusDays(7));
        waiting.setCar(reservation.getCar());
        reservationRepository.save(waiting);
        String saleId = paymentService.enregistrerAcompteAvecVente(
                request(reservation, new BigDecimal("300")), null).getSale().getId();
        assertThrows(ResponseStatusException.class,
                () -> paymentService.enregistrerAcompteAvecVente(request(waiting, new BigDecimal("300")), null));
        assertThrows(ResponseStatusException.class, () -> reservationService.annulerReservation(reservation.getId()));

        // Avant la date limite : refusé
        assertThrows(ResponseStatusException.class,
                () -> saleService.annulerApresAcompte(saleId, "Renonce", "admin@example.test"));
        Sale sale = saleRepository.findById(saleId).orElseThrow();
        sale.setDueDate(LocalDate.now().minusDays(1));
        saleRepository.save(sale);
        BigDecimal revenue = saleRepository.sumSellingPrices();
        long sold = saleRepository.countByCancelledAtIsNull();

        saleService.annulerApresAcompte(saleId, " Le client renonce ", "admin@example.test");

        sale = saleRepository.findById(saleId).orElseThrow();
        assertEquals("Le client renonce", sale.getCancelReason());
        assertEquals(0, new BigDecimal("300").compareTo(paymentRepository.sumMontantBySaleId(saleId)));
        assertEquals("ST006", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus().getId());
        assertEquals("ST001", carRepository.findById(reservation.getCar().getId()).orElseThrow().getStatus().getId());
        assertFalse(isDeposit(reservation));
        assertFalse(isLate(sale));
        // Seul l'acompte conservé reste dans le chiffre d'affaires
        assertEquals(0, revenue.subtract(new BigDecimal("700")).compareTo(saleRepository.sumSellingPrices()));
        assertEquals(sold - 1, saleRepository.countByCancelledAtIsNull());

        assertThrows(ResponseStatusException.class,
                () -> saleService.annulerApresAcompte(saleId, "Encore", "admin@example.test"));
        assertThrows(ResponseStatusException.class, () -> paymentService.enregistrerPaiement(
                new PaymentRequest(saleId, BigDecimal.ONE, null, "R", null, null), null));
        // L'autre client, bloqué jusque-là, peut verser son acompte
        assertFalse(paymentService.enregistrerAcompteAvecVente(request(waiting, new BigDecimal("300")), null)
                .getSale().getId().equals(saleId));
        assertTrue(isDeposit(waiting));
    }

    @Test
    void fullyPaidSaleCannotBeCancelled() {
        String saleId = paymentService.enregistrerAcompteAvecVente(request(
                reservation(LocalDate.now().plusDays(7)), new BigDecimal("1000")), null).getSale().getId();
        assertThrows(ResponseStatusException.class,
                () -> saleService.annulerApresAcompte(saleId, "Renonce", "admin@example.test"));
    }

    @Test
    void proofIsStoredInTheDatabase() {
        byte[] content = {1, 2, 3, 4};
        Payment payment = paymentService.enregistrerAcompteAvecVente(
                request(reservation(LocalDate.now().plusDays(7)), new BigDecimal("300")),
                new MockMultipartFile("justificatif", "recu.png", "image/png", content));

        assertEquals(Base64.getEncoder().encodeToString(content),
                proofRepository.findById(payment.getId()).orElseThrow().getContent());
        assertArrayEquals(content, paymentService.findJustificatif(payment.getId()).content());
        assertEquals("image/png", paymentService.findJustificatif(payment.getId()).contentType());
        assertThrows(ResponseStatusException.class, () -> paymentService.enregistrerAcompteAvecVente(
                request(reservation(LocalDate.now().plusDays(7)), new BigDecimal("300")),
                new MockMultipartFile("justificatif", "x.html", "text/html", content)));
    }

    @Test
    void cardReferenceIsOptionalButChequeNeedsReferenceAndProof() {
        PaymentRules.valider("PCAT005", "", true);
        assertThrows(ResponseStatusException.class, () -> PaymentRules.valider("PCAT005", "", false));
        PaymentRules.valider("PCAT004", "CHQ-1", true);
        assertThrows(ResponseStatusException.class, () -> PaymentRules.valider("PCAT004", "", true));
        assertThrows(ResponseStatusException.class, () -> PaymentRules.valider("PCAT004", "CHQ-1", false));
    }

    // ---------- Outils ----------

    /** Nombre d'acomptes acceptés quand les deux sont envoyés en même temps. */
    private long depositTogether(Reservation first, Reservation second) throws Exception {
        List<ReservationDepositRequest> requests = List.of(
                request(first, new BigDecimal("300")), request(second, new BigDecimal("300")));
        CountDownLatch start = new CountDownLatch(1);
        List<CompletableFuture<Boolean>> results = requests.stream().map(item -> CompletableFuture.supplyAsync(() -> {
            try {
                start.await();
                paymentService.enregistrerAcompteAvecVente(item, null);
                return true;
            } catch (Exception refused) {
                return false;
            }
        })).toList();
        start.countDown();
        long accepted = 0;
        for (CompletableFuture<Boolean> result : results) {
            accepted += result.get(20, TimeUnit.SECONDS) ? 1 : 0;
        }
        return accepted;
    }

    private boolean isDeposit(Reservation reservation) {
        return reservationService.getReservationsAvecAcompte().stream()
                .anyMatch(item -> item.getId().equals(reservation.getId()));
    }

    private boolean isUnpaid(Reservation reservation) {
        return reservationService.getReservationsConfirmeesSansPaiement().stream()
                .anyMatch(item -> item.getId().equals(reservation.getId()));
    }

    private boolean isLate(Sale sale) {
        return saleRepository.findPaiementsEnRetard(LocalDate.now()).stream()
                .anyMatch(item -> item.getId().equals(sale.getId()));
    }

    private ReservationDepositRequest request(Reservation reservation, BigDecimal amount) {
        PaymentCategory cash = new PaymentCategory();
        cash.setPaymentCategory("Espèces");
        cash = paymentCategoryRepository.save(cash);
        return new ReservationDepositRequest(reservation.getId(), new BigDecimal("1000"),
                LocalDate.now().plusDays(30), amount, null, "REF-TEST", cash.getId());
    }

    private Reservation reservation(LocalDate expirationDate) {
        status("ST002");
        status("ST003");
        status("ST006");
        if (!movementTypeRepository.existsById("MVT002")) {
            MovementType exit = new MovementType();
            exit.setId("MVT002");
            movementTypeRepository.save(exit);
        }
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
        car.setBrand(brandRepository.save(brand));
        car.setCategory(categoryRepository.save(category));
        car.setFuelType(fuelTypeRepository.save(fuelType));
        car.setStatus(status("ST001"));
        return carRepository.save(car);
    }
}
