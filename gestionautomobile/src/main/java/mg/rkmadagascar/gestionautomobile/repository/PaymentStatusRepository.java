package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PaymentStatusRepository extends JpaRepository<PaymentStatus, String> {
    /** Premier statut portant ce libellé (casse ignorée) : tolère les doublons en base. */
    Optional<PaymentStatus> findFirstByLibelleIgnoreCaseOrderByIdAsc(String libelle);

    default Optional<PaymentStatus> findByLibelleIgnoreCase(String libelle) {
        return findFirstByLibelleIgnoreCaseOrderByIdAsc(libelle);
    }
}
