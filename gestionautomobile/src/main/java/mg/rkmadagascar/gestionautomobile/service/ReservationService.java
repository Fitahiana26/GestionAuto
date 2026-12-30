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
    private static final String CANCELLED_STATUS_ID = "ST006";
    private static final String ARCHIVED_CAR_STATUS_ID = "ST007";
    /** Statut de la voiture une fois l'acompte versé (même identifiant que la réservation confirmée). */
    static final String RESERVED_CAR_STATUS_ID = "ST002";
    static final String AVAILABLE_CAR_STATUS_ID = "ST001";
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
        return createForUser(carId, owner);
    }

    @Transactional
    public Reservation createForClient(String carId, String clientId) {
        User client = userRepository.findById(clientId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));
        if (client.getRole() == null || !"CLIENT".equalsIgnoreCase(client.getRole().getLibelle())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La réservation doit être associée à un compte client");
        }
        return createForUser(carId, client);
    }

    /**
     * Même règle pour un client du site et pour un client enregistré à l'agence.
     * Une voiture peut être réservée par plusieurs clients : chaque réservation est indépendante.
     */
    private Reservation createForUser(String carId, User owner) {
        Car car = carRepository.findById(carId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Voiture introuvable : " + carId));
        ensureReservable(car, owner.getId());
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

    /**
     * Une voiture vendue, archivée ou déjà réservée avec acompte ne se réserve plus. Avant l'acompte,
     * plusieurs clients peuvent la réserver : seul le doublon du même client sur la même voiture est refusé.
     */
    private void ensureReservable(Car car, String userId) {
        LocalDate today = LocalDate.now();
        String carStatusId = car.getStatus() == null ? null : car.getStatus().getId();
        if (SOLD_CAR_STATUS_ID.equals(carStatusId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà vendue");
        }
        if (ARCHIVED_CAR_STATUS_ID.equals(carStatusId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture n'est plus proposée à la vente");
        }
        // Le statut de la voiture peut être en retard (anciennes données) : une réservation
        // confirmée sur la voiture suffit à la bloquer.
        if (RESERVED_CAR_STATUS_ID.equals(carStatusId)
                || repository.existsByCarIdAndStatusId(car.getId(), CONFIRMED_STATUS_ID)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un acompte a déjà été versé pour cette voiture : elle n'est plus disponible à la réservation");
        }
        if (repository.existsActiveByCarIdAndUserId(
                car.getId(), userId, PENDING_STATUS_ID, CONFIRMED_STATUS_ID, today)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce client a déjà une réservation en cours pour cette voiture");
        }
        if (repository.countActiveByUserId(userId, PENDING_STATUS_ID, CONFIRMED_STATUS_ID, today)
                >= MAX_ACTIVE_RESERVATIONS_PER_USER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nombre maximal de réservations en cours atteint pour ce client ("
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
        Reservation existing = findReservation(id);
        // Seul un paiement confirme une réservation, sinon elle passerait pour un acompte sans en avoir un.
        if (entity.getStatus() != null && CONFIRMED_STATUS_ID.equals(entity.getStatus().getId())
                && (existing.getStatus() == null || !CONFIRMED_STATUS_ID.equals(existing.getStatus().getId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La réservation sera confirmée après l'enregistrement de l'acompte");
        }
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findReservation(id);
        repository.deleteById(id);
    }

    /**
     * Réservations en attente, chacune avec son propre statut : la réservation d'un autre client sur
     * la même voiture ne les modifie pas. Une réservation expirée reste dans la liste (marquée "expired")
     * pour que l'administrateur l'expire ; les autres sont annulées par l'administrateur s'il le faut.
     */
    @Transactional(readOnly = true)
    public List<Reservation> getReservationsNonConfirmees() {
        return repository.findByStatusId(PENDING_STATUS_ID);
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
        if (reservation.getCar().getStatus() != null
                && SOLD_CAR_STATUS_ID.equals(reservation.getCar().getStatus().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette voiture est déjà vendue : la réservation ne peut plus être confirmée");
        }
        // Une voiture n'est vendue qu'une fois : le premier client qui verse l'acompte l'emporte.
        if (repository.existsConfirmedByCarIdForOtherUser(
                reservation.getCar().getId(), reservation.getUser().getId(), CONFIRMED_STATUS_ID)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un autre client a déjà versé un acompte pour cette voiture");
        }

        Sale sale = saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull(
                        reservation.getCar().getId(), reservation.getUser().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Une vente doit être créée avant la confirmation de la réservation"));
        if (!paymentRepository.existsBySaleId(sale.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La réservation sera confirmée après l'enregistrement de l'acompte");
        }

        // Seule cette réservation change de statut : celles des autres clients restent inchangées.
        changeStatus(reservation, CONFIRMED_STATUS_ID, CONFIRMATION_MOVEMENT_TYPES);
        Reservation confirmed = repository.save(reservation);

        // Acompte versé : la voiture passe "Réservé" et sort des listes de voitures proposées.
        Car car = reservation.getCar();
        car.setStatus(findStatus(RESERVED_CAR_STATUS_ID));
        carRepository.saveAndFlush(car);
        return confirmed;
    }

    /**
     * Acomptes en cours, d'après les paiements enregistrés et non d'après le seul statut de la
     * réservation : une vente soldée n'y figure plus, elle reste dans les ventes et paiements.
     */
    @Transactional(readOnly = true)
    public List<Reservation> getReservationsAvecAcompte() {
        return repository.findWithPartialPayment(CONFIRMED_STATUS_ID);
    }

    /** Réservations confirmées sans aucun paiement : elles bloquent la voiture et doivent être vérifiées. */
    @Transactional(readOnly = true)
    public List<Reservation> getReservationsConfirmeesSansPaiement() {
        return repository.findConfirmedWithoutPayment(CONFIRMED_STATUS_ID);
    }

    @Transactional
    public Reservation annulerReservation(String id) {
        Reservation reservation = findReservation(id);
        String statusId = reservation.getStatus() == null ? null : reservation.getStatus().getId();
        if (!PENDING_STATUS_ID.equals(statusId) && !CONFIRMED_STATUS_ID.equals(statusId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette réservation ne peut pas être annulée");
        }
        if (CONFIRMED_STATUS_ID.equals(statusId)) {
            Sale sale = saleRepository.findFirstByCarIdAndUserIdAndCancelledAtIsNull(
                    reservation.getCar().getId(), reservation.getUser().getId()).orElse(null);
            if (sale != null && paymentRepository.existsBySaleId(sale.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un acompte a été versé : utilisez la page Renonciations pour annuler la vente " + sale.getId());
            }
            annulerReservationsConfirmees(reservation.getCar(), reservation.getUser().getId());
            return reservation;
        }
        changeStatus(reservation, CANCELLED_STATUS_ID, CANCELLATION_MOVEMENT_TYPES);
        return repository.save(reservation);
    }

    /**
     * Annule la réservation confirmée du client et remet la voiture en vente. Les réservations
     * en attente des autres clients, bloquées par l'acompte, redeviennent utilisables.
     */
    @Transactional
    public void annulerReservationsConfirmees(Car car, String userId) {
        for (Reservation reservation :
                repository.findByCarIdAndUserIdAndStatusId(car.getId(), userId, CONFIRMED_STATUS_ID)) {
            changeStatus(reservation, CANCELLED_STATUS_ID, CANCELLATION_MOVEMENT_TYPES);
            repository.save(reservation);
        }
        if (car.getStatus() != null && RESERVED_CAR_STATUS_ID.equals(car.getStatus().getId())) {
            car.setStatus(findStatus(AVAILABLE_CAR_STATUS_ID));
            carRepository.save(car);
        }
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
