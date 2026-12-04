package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.MouvementReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.ReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    @InjectMocks
    private ReservationService reservationService;

    @Test
    void createsReservationForSelectedClient() {
        User client = new User();
        client.setId("client-1");
        client.setEmail("client@example.com");
        Role clientRole = new Role();
        clientRole.setLibelle("CLIENT");
        client.setRole(clientRole);

        Status available = new Status();
        available.setId("ST001");
        available.setLibelle("Disponible");
        Car car = new Car();
        car.setId("car-1");
        car.setStatus(available);

        Status pending = new Status();
        pending.setId("ST009");
        when(userRepository.findById("client-1")).thenReturn(Optional.of(client));
        when(carRepository.findById("car-1")).thenReturn(Optional.of(car));
        when(reservationRepository.existsByCarIdAndStatusId("car-1", "ST002")).thenReturn(false);
        when(reservationRepository.existsByCarIdAndUserEmailAndStatusIdIn(
                eq("car-1"), eq("client@example.com"), anyCollection())).thenReturn(false);
        when(reservationRepository.countByUserEmailAndStatusIdIn(
                eq("client@example.com"), anyCollection())).thenReturn(0L);
        when(statusRepository.findById("ST009")).thenReturn(Optional.of(pending));
        when(reservationRepository.nextIdNumber()).thenReturn(8L);
        when(mouvementReservationRepository
                .findFirstByTypeMvtOrderByIdAsc("CREATION_RESERVATION")).thenReturn(Optional.empty());
        when(mouvementReservationRepository.nextIdNumber()).thenReturn(5L);
        when(mouvementReservationRepository.save(any(MouvementReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation reservation = reservationService.createForClient("car-1", "client-1");

        assertEquals("RES008", reservation.getId());
        assertEquals("MR005", reservation.getMouvementReservation().getId());
        assertSame(client, reservation.getUser());
        assertSame(car, reservation.getCar());
        assertSame(pending, reservation.getStatus());
    }
}
