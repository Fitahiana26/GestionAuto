package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, String> {

    @Query(value = "SELECT nextval('reservation_id_seq')", nativeQuery = true)
    long nextIdNumber();

    List<Reservation> findByCarId(String carId);
    List<Reservation> findByStatusId(String statusId);
    List<Reservation> findByMouvementReservationId(String mouvementReservationId);
    List<Reservation> findByUserId(String userId);
    List<Reservation> findByUserEmail(String email);
    java.util.Optional<Reservation> findByIdAndUserEmail(String id, String email);
    Optional<Reservation> findById(String id);

    /** Lit la réservation en la verrouillant : un double envoi du même acompte est refusé. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reservation r WHERE r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") String id);

    List<Reservation> findByCarIdAndUserIdAndStatusId(String carId, String userId, String statusId);

    boolean existsByCarIdAndStatusId(String carId, String statusId);

    List<Reservation> findByCarIdAndStatusIdAndIdNot(String carId, String statusId, String id);

    /*
     * Réservation "en cours" : confirmée, ou en attente et pas encore expirée.
     * Une réservation en attente sans date d'expiration (anciennes données) est comptée comme en cours.
     */
    String ACTIVE_CONDITION = "(r.status.id = :confirmedId OR (r.status.id = :pendingId"
            + " AND (r.expirationDate IS NULL OR r.expirationDate >= :today)))";

    // Recherches par identifiant du client : un client enregistré à l'agence peut ne pas avoir d'email.
    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.car.id = :carId AND r.user.id = :userId AND "
            + ACTIVE_CONDITION)
    boolean existsActiveByCarIdAndUserId(@Param("carId") String carId, @Param("userId") String userId,
            @Param("pendingId") String pendingId, @Param("confirmedId") String confirmedId,
            @Param("today") LocalDate today);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.user.id = :userId AND " + ACTIVE_CONDITION)
    long countActiveByUserId(@Param("userId") String userId,
            @Param("pendingId") String pendingId, @Param("confirmedId") String confirmedId,
            @Param("today") LocalDate today);

    /** Réservations dont le client a versé un acompte sans avoir encore tout payé. */
    @Query("""
        SELECT r FROM Reservation r
        WHERE r.status.id = :confirmedId AND EXISTS (
            SELECT s.id FROM Sale s
            WHERE s.car.id = r.car.id AND s.user.id = r.user.id AND s.cancelledAt IS NULL
            AND EXISTS (SELECT p.id FROM Payment p WHERE p.sale.id = s.id)
            AND (s.remainingAmount > 0 OR (s.remainingAmount IS NULL AND s.sellingPrice >
                (SELECT COALESCE(SUM(p2.montant), 0) FROM Payment p2 WHERE p2.sale.id = s.id))))
        ORDER BY r.reservationDate DESC, r.id DESC
    """)
    List<Reservation> findWithPartialPayment(@Param("confirmedId") String confirmedId);

    /** Réservations confirmées alors qu'aucun paiement n'est enregistré : données à vérifier. */
    @Query("""
        SELECT r FROM Reservation r
        WHERE r.status.id = :confirmedId AND NOT EXISTS (
            SELECT p.id FROM Payment p
            WHERE p.sale.car.id = r.car.id AND p.sale.user.id = r.user.id AND p.sale.cancelledAt IS NULL)
        ORDER BY r.reservationDate DESC, r.id DESC
    """)
    List<Reservation> findConfirmedWithoutPayment(@Param("confirmedId") String confirmedId);

    /** Vrai si un AUTRE client a une réservation confirmée (acompte versé) sur cette voiture. */
    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.car.id = :carId AND r.status.id = :confirmedId"
            + " AND r.user.id <> :userId")
    boolean existsConfirmedByCarIdForOtherUser(@Param("carId") String carId, @Param("userId") String userId,
            @Param("confirmedId") String confirmedId);
}
