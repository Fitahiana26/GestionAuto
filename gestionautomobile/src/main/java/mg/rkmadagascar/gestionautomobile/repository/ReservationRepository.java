package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Collection;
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

    boolean existsByCarIdAndUserEmailAndStatusIdIn(String carId, String email, Collection<String> statusIds);

    long countByUserEmailAndStatusIdIn(String email, Collection<String> statusIds);
}
