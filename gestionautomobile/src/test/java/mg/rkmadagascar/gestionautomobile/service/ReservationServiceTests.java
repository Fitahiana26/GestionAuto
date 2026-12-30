package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.MouvementReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.ReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTests {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StatusRepository statusRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private MouvementReservationRepository mouvementReservationRepository;

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private ReservationService reservationService;

    private static Status status(String id) {
        Status status = new Status();
        status.setId(id);
        return status;
    }

    private static Car car(String id) {
        Car car = new Car();
        car.setId(id);
        return car;
    }

    private static Reservation pendingReservation(String id, Car car, LocalDate expirationDate) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setCar(car);
        reservation.setStatus(status("ST009"));
        reservation.setReservationDate(expirationDate.minusDays(Reservation.VALIDITY_DAYS));
        reservation.setExpirationDate(expirationDate);
        return reservation;
    }

    private static MouvementReservation movement(String id, String type) {
        MouvementReservation movement = new MouvementReservation();
        movement.setId(id);
        movement.setTypeMvt(type);
        return movement;
    }

    @Test
    void createsReservationForSelectedClient() {
        User client = new User();
        client.setId("client-1");
        client.setEmail("client@example.com");
        Role clientRole = new Role();
        clientRole.setLibelle("CLIENT");
        client.setRole(clientRole);

        Status available = status("ST001");
        available.setLibelle("Disponible");
        Car car = car("car-1");
        car.setStatus(available);

        Status pending = status("ST009");
        when(userRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(carRepository.findById("car-1")).thenReturn(Optional.of(car));
        when(reservationRepository.existsActiveByCarIdAndUserId(
                eq("car-1"), eq("client-1"), eq("ST009"), eq("ST002"), any())).thenReturn(false);
        when(reservationRepository.countActiveByUserId(
                eq("client-1"), eq("ST009"), eq("ST002"), any())).thenReturn(0L);
        when(statusRepository.findById("ST009")).thenReturn(Optional.of(pending));
        when(reservationRepository.nextIdNumber()).thenReturn(8L);
        when(reservationRepository.existsById("RES008")).thenReturn(false);
        when(mouvementReservationRepository.findFirstByTypeMvtInOrderByIdAsc(anyCollection()))
                .thenReturn(Optional.empty());
        when(mouvementReservationRepository.nextIdNumber()).thenReturn(5L);
        when(mouvementReservationRepository.existsById("MR005")).thenReturn(false);
        when(mouvementReservationRepository.save(any(MouvementReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation reservation = reservationService.createForClient("car-1", "client-1");

        assertEquals("RES008", reservation.getId());
        assertEquals("MR005", reservation.getMouvementReservation().getId());
        assertEquals("CREATION_RESERVATION", reservation.getMouvementReservation().getTypeMvt());
        assertEquals(LocalDate.now().plusDays(Reservation.VALIDITY_DAYS), reservation.getExpirationDate());
        assertSame(client, reservation.getUser());
        assertSame(car, reservation.getCar());
        assertSame(pending, reservation.getStatus());
    }

    @Test
    void skipsReservationIdAlreadyUsedInsteadOfOverwritingIt() {
        User client = new User();
        client.setEmail("client@example.com");
        when(userRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(carRepository.findById("car-1")).thenReturn(Optional.of(car("car-1")));
        when(statusRepository.findById("ST009")).thenReturn(Optional.of(status("ST009")));
        when(reservationRepository.nextIdNumber()).thenReturn(1L, 2L, 10L);
        when(reservationRepository.existsById("RES001")).thenReturn(true);
        when(reservationRepository.existsById("RES002")).thenReturn(true);
        when(reservationRepository.existsById("RES010")).thenReturn(false);
        when(mouvementReservationRepository.findFirstByTypeMvtInOrderByIdAsc(anyCollection()))
                .thenReturn(Optional.of(movement("MR001", "CREATION")));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation reservation = reservationService.create("car-1", "client@example.com");

        assertEquals("RES010", reservation.getId());
        assertEquals("MR001", reservation.getMouvementReservation().getId());
    }

    @Test
    void carWithDepositCannotBeReservedAgain() {
        User client = new User();
        client.setId("client-2");
        client.setEmail("client2@example.com");
        Car car = car("CAR007");
        car.setStatus(status("ST002"));
        when(userRepository.findByEmail("client2@example.com")).thenReturn(Optional.of(client));
        when(carRepository.findById("CAR007")).thenReturn(Optional.of(car));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reservationService.create("CAR007", "client2@example.com"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void carStillAvailableButWithConfirmedReservationCannotBeReservedAgain() {
        User client = new User();
        client.setId("client-2");
        client.setEmail("client2@example.com");
        Car car = car("CAR007");
        car.setStatus(status("ST001"));
        when(userRepository.findByEmail("client2@example.com")).thenReturn(Optional.of(client));
        when(carRepository.findById("CAR007")).thenReturn(Optional.of(car));
        when(reservationRepository.existsByCarIdAndStatusId("CAR007", "ST002")).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> reservationService.create("CAR007", "client2@example.com"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void refusesSecondActiveReservationOfSameClientOnSameCar() {
        User client = new User();
        client.setId("client-1");
        client.setEmail("client@example.com");
        when(userRepository.findByEmail("client@example.com")).thenReturn(Optional.of(client));
        when(carRepository.findById("CAR007")).thenReturn(Optional.of(car("CAR007")));
        when(reservationRepository.existsActiveByCarIdAndUserId(
                eq("CAR007"), eq("client-1"), eq("ST009"), eq("ST002"), any())).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reservationService.create("CAR007", "client@example.com"));
        assertEquals(409, error.getStatusCode().value());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void pendingListKeepsEveryReservationWithItsOwnStatus() {
        LocalDate today = LocalDate.now();
        Reservation onConfirmedCar = pendingReservation("RES009", car("CAR001"), today.plusDays(3));
        Reservation expired = pendingReservation("RES006", car("CAR008"), today.minusDays(5));
        Reservation valid = pendingReservation("RES010", car("CAR004"), today.plusDays(2));
        when(reservationRepository.findByStatusId("ST009")).thenReturn(List.of(onConfirmedCar, expired, valid));

        List<Reservation> result = reservationService.getReservationsNonConfirmees();

        assertEquals(List.of(onConfirmedCar, expired, valid), result);
        assertTrue(expired.isExpired());
        assertFalse(valid.isExpired());
        assertEquals("ST009", onConfirmedCar.getStatus().getId());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void confirmationLeavesOtherClientsReservationsUnchanged() {
        LocalDate today = LocalDate.now();
        User client = new User();
        client.setId("USR001");
        Reservation reservation = pendingReservation("RES008", car("CAR008"), today.plusDays(2));
        reservation.setUser(client);
        Sale sale = new Sale();
        sale.setId("SAL001");

        when(reservationRepository.findById("RES008")).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsConfirmedByCarIdForOtherUser("CAR008", "USR001", "ST002")).thenReturn(false);
        when(saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull("CAR008", "USR001")).thenReturn(Optional.of(sale));
        when(paymentRepository.existsBySaleId("SAL001")).thenReturn(true);
        when(statusRepository.findById("ST002")).thenReturn(Optional.of(status("ST002")));
        when(mouvementReservationRepository.findFirstByTypeMvtInOrderByIdAsc(List.of("CONFIRMATION")))
                .thenReturn(Optional.of(movement("MR002", "CONFIRMATION")));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation confirmed = reservationService.confirmerReservation("RES008");

        assertEquals("ST002", confirmed.getStatus().getId());
        assertEquals("ST002", confirmed.getCar().getStatus().getId());
        assertEquals("MR002", confirmed.getMouvementReservation().getId());
        verify(reservationRepository).save(reservation);
        verify(carRepository).saveAndFlush(reservation.getCar());
        verify(reservationRepository, never()).findByCarIdAndStatusIdAndIdNot(anyString(), anyString(), anyString());
    }

    @Test
    void refusesConfirmationWhenAnotherClientAlreadyPaidDeposit() {
        User client = new User();
        client.setId("USR002");
        Reservation reservation = pendingReservation("RES011", car("CAR007"), LocalDate.now().plusDays(2));
        reservation.setUser(client);
        when(reservationRepository.findById("RES011")).thenReturn(Optional.of(reservation));
        when(reservationRepository.existsConfirmedByCarIdForOtherUser("CAR007", "USR002", "ST002")).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reservationService.confirmerReservation("RES011"));
        assertEquals(409, error.getStatusCode().value());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void refusesToConfirmExpiredReservation() {
        Reservation expired = pendingReservation("RES006", car("CAR008"), LocalDate.now().minusDays(1));
        when(reservationRepository.findById("RES006")).thenReturn(Optional.of(expired));

        assertThrows(ResponseStatusException.class, () -> reservationService.confirmerReservation("RES006"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void expiresOnlyReservationsWhoseDateIsPast() {
        Reservation expired = pendingReservation("RES006", car("CAR008"), LocalDate.now().minusDays(1));
        Reservation notYet = pendingReservation("RES010", car("CAR004"), LocalDate.now());
        when(reservationRepository.findById("RES006")).thenReturn(Optional.of(expired));
        when(reservationRepository.findById("RES010")).thenReturn(Optional.of(notYet));
        when(statusRepository.findById("ST006")).thenReturn(Optional.of(status("ST006")));
        when(mouvementReservationRepository.findFirstByTypeMvtInOrderByIdAsc(List.of("EXPIRATION")))
                .thenReturn(Optional.of(movement("MR004", "EXPIRATION")));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.expirerReservation("RES006");

        assertEquals("ST006", result.getStatus().getId());
        assertEquals("MR004", result.getMouvementReservation().getId());
        assertThrows(ResponseStatusException.class, () -> reservationService.expirerReservation("RES010"));
    }

    @Test
    void reservationWithoutExpirationDateExpiresSevenDaysAfterItsCreation() {
        Reservation legacy = new Reservation();
        legacy.setReservationDate(LocalDate.now().minusDays(Reservation.VALIDITY_DAYS + 1));
        assertTrue(legacy.isExpired());

        legacy.setReservationDate(LocalDate.now().minusDays(Reservation.VALIDITY_DAYS));
        assertFalse(legacy.isExpired());
    }

    @Test
    void cancellingUnknownReservationIsNotFoundInsteadOfServerError() {
        when(reservationRepository.findById(anyString())).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> reservationService.annulerReservation("RES999"));
        assertEquals(404, error.getStatusCode().value());
    }
}
