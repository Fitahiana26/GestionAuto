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

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final String PENDING_STATUS_ID = "ST009";
    private static final String CONFIRMED_STATUS_ID = "ST002";
    private static final String SOLD_CAR_STATUS_ID = "ST003";
    private static final String CANCELLED_STATUS_ID = "ST006";
    /** Nombre maximal de réservations en cours (en attente non expirées, ou confirmées) par utilisateur. */
    static final int MAX_ACTIVE_RESERVATIONS_PER_USER = 3;

    // Types de mouvement : le premier est celui créé s'il n'existe pas encore,
    // les suivants sont des libellés déjà présents dans d'anciennes bases.
    private static final List<String> CREATION_MOVEMENT_TYPES = List.of("CREATION_RESERVATION", "CREATION");
    private static final List<String> CONFIRMATION_MOVEMENT_TYPES = List.of("CONFIRMATION");
    private static final List<String> CANCELLATION_MOVEMENT_TYPES = List.of("ANNULATION");
    private static final List<String> EXPIRATION_MOVEMENT_TYPES = List.of("EXPIRATION");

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
        Status pendingStatus = findStatus(PENDING_STATUS_ID);

        LocalDate today = LocalDate.now();
        Reservation reservation = new Reservation();
        reservation.setId(nextReservationId());
        reservation.setReservationDate(today);
        reservation.setExpirationDate(today.plusDays(Reservation.VALIDITY_DAYS));
        reservation.setCar(car);
        reservation.setStatus(pendingStatus);
        reservation.setMouvementReservation(findOrCreateMovement(CREATION_MOVEMENT_TYPES));
        reservation.setUser(owner);
        return repository.save(reservation);
    }

    private void ensureReservable(Car car, String userEmail) {
        LocalDate today = LocalDate.now();
        if (car.getStatus() != null && SOLD_CAR_STATUS_ID.equals(car.getStatus().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà vendue");
        }
        if (repository.existsByCarIdAndStatusId(car.getId(), CONFIRMED_STATUS_ID)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà réservée");
        }
        if (repository.existsActiveByCarIdAndUserEmail(
                car.getId(), userEmail, PENDING_STATUS_ID, CONFIRMED_STATUS_ID, today)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous avez déjà une réservation en cours pour cette voiture");
        }
        if (repository.countActiveByUserEmail(userEmail, PENDING_STATUS_ID, CONFIRMED_STATUS_ID, today)
                >= MAX_ACTIVE_RESERVATIONS_PER_USER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous avez atteint le nombre maximal de réservations en cours ("
                            + MAX_ACTIVE_RESERVATIONS_PER_USER + ")");
        }
    }

    /**
     * Identifiant RESxxx libre. L'identifiant est fixé avant save() : si le compteur était en retard
     * sur les données, save() écraserait une réservation existante au lieu d'en créer une.
     */
    private String nextReservationId() {
        String id;
        do {
            id = String.format("RES%03d", repository.nextIdNumber());
        } while (repository.existsById(id));
        return id;
    }

    private MouvementReservation findOrCreateMovement(List<String> types) {
        return mouvementReservationRepository.findFirstByTypeMvtInOrderByIdAsc(types).orElseGet(() -> {
            MouvementReservation movement = new MouvementReservation();
            String id;
            do {
                id = String.format("MR%03d", mouvementReservationRepository.nextIdNumber());
            } while (mouvementReservationRepository.existsById(id));
            movement.setId(id);
            movement.setTypeMvt(types.get(0));
            return mouvementReservationRepository.save(movement);
        });
    }

    private Status findStatus(String statusId) {
        return statusRepository.findById(statusId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Statut introuvable dans la table status : " + statusId));
    }

    private Reservation findReservation(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable : " + id));
    }

    private static boolean isPending(Reservation reservation) {
        return reservation.getStatus() != null && PENDING_STATUS_ID.equals(reservation.getStatus().getId());
    }

    private void changeStatus(Reservation reservation, String statusId, List<String> movementTypes) {
        reservation.setStatus(findStatus(statusId));
        reservation.setMouvementReservation(findOrCreateMovement(movementTypes));
    }

    @Transactional
    public Reservation update(String id, Reservation entity) {
        findReservation(id);
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findReservation(id);
        repository.deleteById(id);
    }

    /**
     * Réservations en attente. Pour chacune, on regarde d'abord la date d'expiration :
     * une réservation expirée reste dans la liste (marquée "expired") pour que l'administrateur l'expire.
     * Sinon, si la voiture a déjà une réservation confirmée, la réservation en attente est annulée
     * automatiquement et retirée de la liste.
     */
    @Transactional
    public List<Reservation> getReservationsNonConfirmees() {
        List<Reservation> pending = repository.findByStatusId(PENDING_STATUS_ID);
        List<Reservation> result = new ArrayList<>();
        for (Reservation reservation : pending) {
            if (!reservation.isExpired()
                    && reservation.getCar() != null
                    && repository.existsByCarIdAndStatusId(reservation.getCar().getId(), CONFIRMED_STATUS_ID)) {
                changeStatus(reservation, CANCELLED_STATUS_ID, CANCELLATION_MOVEMENT_TYPES);
                repository.save(reservation);
            } else {
                result.add(reservation);
            }
        }
        return result;
    }

    @Transactional
    public Reservation confirmerReservation(String id) {
        Reservation reservation = findReservation(id);

        if (!isPending(reservation)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette réservation n'est pas en attente de confirmation");
        }
        if (reservation.isExpired()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette réservation a expiré le " + reservation.getEffectiveExpirationDate()
                            + " : elle ne peut plus être confirmée");
        }
        if (reservation.getCar() == null || reservation.getUser() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La réservation doit avoir un client et une voiture");
        }
        if (repository.existsByCarIdAndStatusId(reservation.getCar().getId(), CONFIRMED_STATUS_ID)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette voiture a déjà une réservation confirmée");
        }

        Sale sale = saleRepository.findFirstByCarIdAndUserId(
                        reservation.getCar().getId(), reservation.getUser().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Une vente doit être créée avant la confirmation de la réservation"));
        if (!paymentRepository.existsBySaleId(sale.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La réservation sera confirmée après l'enregistrement de l'acompte");
        }

        changeStatus(reservation, CONFIRMED_STATUS_ID, CONFIRMATION_MOVEMENT_TYPES);
        Reservation confirmed = repository.save(reservation);

        // La voiture est désormais réservée : les autres demandes en attente sur cette voiture sont annulées.
        for (Reservation other : repository.findByCarIdAndStatusIdAndIdNot(
                reservation.getCar().getId(), PENDING_STATUS_ID, reservation.getId())) {
            changeStatus(other, CANCELLED_STATUS_ID, CANCELLATION_MOVEMENT_TYPES);
            repository.save(other);
        }
        return confirmed;
    }

    @Transactional(readOnly = true)
    public List<Reservation> getReservationsConfirmees() {
        return repository.findByStatusId(CONFIRMED_STATUS_ID);
    }

    @Transactional
    public Reservation annulerReservation(String id) {
        Reservation reservation = findReservation(id);
        String statusId = reservation.getStatus() == null ? null : reservation.getStatus().getId();
        if (!PENDING_STATUS_ID.equals(statusId) && !CONFIRMED_STATUS_ID.equals(statusId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette réservation ne peut pas être annulée");
        }
        changeStatus(reservation, CANCELLED_STATUS_ID, CANCELLATION_MOVEMENT_TYPES);
        return repository.save(reservation);
    }

    /** Expire une réservation en attente dont la date d'expiration est dépassée (action de l'administrateur). */
    @Transactional
    public Reservation expirerReservation(String id) {
        Reservation reservation = findReservation(id);
        if (!isPending(reservation)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une réservation en attente de confirmation peut expirer");
        }
        if (!reservation.isExpired()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette réservation n'est pas encore expirée (expiration le "
                            + reservation.getEffectiveExpirationDate() + ")");
        }
        changeStatus(reservation, CANCELLED_STATUS_ID, EXPIRATION_MOVEMENT_TYPES);
        return repository.save(reservation);
    }
}
