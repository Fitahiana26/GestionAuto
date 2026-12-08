package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.Optional;

@Repository
public interface MouvementReservationRepository extends JpaRepository<MouvementReservation, String> {

    @Query(value = "SELECT nextval('mouvement_reservation_id_seq')", nativeQuery = true)
    long nextIdNumber();

    Optional<MouvementReservation> findFirstByTypeMvtOrderByIdAsc(String typeMvt);

    Optional<MouvementReservation> findFirstByTypeMvtInOrderByIdAsc(Collection<String> typeMvts);
}
