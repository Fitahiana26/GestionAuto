package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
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

    boolean existsByCarIdAndStatusId(String carId, String statusId);

    List<Reservation> findByCarIdAndStatusIdAndIdNot(String carId, String statusId, String id);

    /*
     * Réservation "en cours" : confirmée, ou en attente et pas encore expirée.
     * Une réservation en attente sans date d'expiration (anciennes données) est comptée comme en cours.
     */
    String ACTIVE_CONDITION = "(r.status.id = :confirmedId OR (r.status.id = :pendingId"
            + " AND (r.expirationDate IS NULL OR r.expirationDate >= :today)))";

    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.car.id = :carId AND r.user.email = :email AND "
            + ACTIVE_CONDITION)
    boolean existsActiveByCarIdAndUserEmail(@Param("carId") String carId, @Param("email") String email,
            @Param("pendingId") String pendingId, @Param("confirmedId") String confirmedId,
            @Param("today") LocalDate today);

    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.user.email = :email AND " + ACTIVE_CONDITION)
    long countActiveByUserEmail(@Param("email") String email,
            @Param("pendingId") String pendingId, @Param("confirmedId") String confirmedId,
            @Param("today") LocalDate today);
}
