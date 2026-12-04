package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.MouvementReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.ReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final String PENDING_STATUS_ID = "ST009";
    private static final String CONFIRMED_STATUS_ID = "ST002";
    private static final String SOLD_CAR_STATUS_ID = "ST003";
    private static final List<String> ACTIVE_STATUS_IDS = List.of(PENDING_STATUS_ID, CONFIRMED_STATUS_ID);
    /** Nombre maximal de réservations en cours (en attente ou confirmées) par utilisateur. */
    static final int MAX_ACTIVE_RESERVATIONS_PER_USER = 3;
    private static final String CREATION_MOVEMENT_TYPE = "CREATION_RESERVATION";

    private final ReservationRepository repository;
    private final UserRepository userRepository;
    private final StatusRepository statusRepository;
    private final CarRepository carRepository;
    private final MouvementReservationRepository mouvementReservationRepository;
    private final SaleRepository saleRepository;
    private final PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public List<Reservation> findAllForUser(String email, boolean administrator) {
        return administrator ? repository.findAll() : repository.findByUserEmail(email);
    }

    @Transactional(readOnly = true)
    public Reservation findByIdForUser(String id, String email, boolean administrator) {
        return (administrator ? repository.findById(id) : repository.findByIdAndUserEmail(id, email))
                .orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation introuvable : " + id));
    }

    @Transactional
    public Reservation create(String carId, String userEmail) {
        User owner = userRepository.findByEmail(userEmail).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur authentifié introuvable"));
        return createForUser(carId, owner, false);
    }

    @Transactional
    public Reservation createForClient(String carId, String clientId) {
        User client = userRepository.findById(clientId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));
        if (client.getRole() == null || !"CLIENT".equalsIgnoreCase(client.getRole().getLibelle())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La réservation doit être associée à un compte client");
        }
        return createForUser(carId, client, true);
    }

    private Reservation createForUser(String carId, User owner, boolean requireAvailableCar) {
        Car car = carRepository.findById(carId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Voiture introuvable : " + carId));
        if (requireAvailableCar && (car.getStatus() == null || car.getStatus().getLibelle() == null
                || !"Disponible".equalsIgnoreCase(car.getStatus().getLibelle().trim()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture n'est pas disponible à la réservation");
        }
        ensureReservable(car, owner.getEmail());
        Status pendingStatus = statusRepository.findById(PENDING_STATUS_ID).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Statut de réservation non confirmé introuvable : " + PENDING_STATUS_ID));

        Reservation reservation = new Reservation();
        reservation.setId(String.format("RES%03d", repository.nextIdNumber()));
        reservation.setReservationDate(LocalDate.now());
        reservation.setCar(car);
        reservation.setStatus(pendingStatus);
        reservation.setMouvementReservation(getCreationMovement());
        reservation.setUser(owner);
        return repository.save(reservation);
    }

    private void ensureReservable(Car car, String userEmail) {
        if (car.getStatus() != null && SOLD_CAR_STATUS_ID.equals(car.getStatus().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà vendue");
        }
        if (repository.existsByCarIdAndStatusId(car.getId(), CONFIRMED_STATUS_ID)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà réservée");
        }
        if (repository.existsByCarIdAndUserEmailAndStatusIdIn(car.getId(), userEmail, ACTIVE_STATUS_IDS)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous avez déjà une réservation en cours pour cette voiture");
        }
        if (repository.countByUserEmailAndStatusIdIn(userEmail, ACTIVE_STATUS_IDS) >= MAX_ACTIVE_RESERVATIONS_PER_USER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous avez atteint le nombre maximal de réservations en cours ("
                            + MAX_ACTIVE_RESERVATIONS_PER_USER + ")");
        }
    }

    private MouvementReservation getCreationMovement() {
        return mouvementReservationRepository.findFirstByTypeMvtOrderByIdAsc(CREATION_MOVEMENT_TYPE).orElseGet(() -> {
            MouvementReservation movement = new MouvementReservation();
            movement.setId(String.format("MR%03d", mouvementReservationRepository.nextIdNumber()));
            movement.setTypeMvt(CREATION_MOVEMENT_TYPE);
            return mouvementReservationRepository.save(movement);
        });
    }

    @Transactional
    public Reservation update(String id, Reservation entity) {
        repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation introuvable : " + id));
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation introuvable : " + id));
        repository.deleteById(id);
    }
    @Transactional(readOnly = true)
    public List<Reservation> getReservationsNonConfirmees() {
        return repository.findByStatusId(PENDING_STATUS_ID);
    }

    @Transactional
    public Reservation confirmerReservation(String id) {
        Reservation reservation = repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));

        if (reservation.getStatus() == null
                || !PENDING_STATUS_ID.equals(reservation.getStatus().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette réservation n'est pas en attente de confirmation");
        }
        if (reservation.getCar() == null || reservation.getUser() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La réservation doit avoir un client et une voiture");
        }

        Sale sale = saleRepository.findFirstByCarIdAndUserId(
                        reservation.getCar().getId(), reservation.getUser().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Une vente doit être créée avant la confirmation de la réservation"));
        if (!paymentRepository.existsBySaleId(sale.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La réservation sera confirmée après l'enregistrement de l'acompte");
        }

        Status statusConfirme = statusRepository.findById(CONFIRMED_STATUS_ID)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                                "Statut confirmé introuvable"));

        reservation.setStatus(statusConfirme);
        return repository.save(reservation);
    }

    @Transactional(readOnly = true)
    public List<Reservation> getReservationsConfirmees() {
        return repository.findByStatusId(CONFIRMED_STATUS_ID);
    }

    @Transactional
    public Reservation annulerReservation(String id) {

    // Rechercher la réservation
    Reservation reservation = repository.findById(id)
            .orElseThrow(() ->
                    new RuntimeException("Réservation introuvable"));

    // Vérifier si la réservation peut être annulée
    String statusId = reservation.getStatus().getId();

    if (!statusId.equals("ST009") && !statusId.equals("ST002")) {
        throw new RuntimeException(
                "Cette réservation ne peut pas être annulée"
        );
    }

    // Rechercher le statut Annulé
    Status statusAnnule = statusRepository.findById("ST006")
            .orElseThrow(() ->
                    new RuntimeException("Statut Annulé introuvable"));

    // Modifier le statut
    reservation.setStatus(statusAnnule);

    return repository.save(reservation);
}

}
