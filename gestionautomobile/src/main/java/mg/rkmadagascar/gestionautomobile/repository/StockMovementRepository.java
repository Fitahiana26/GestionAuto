package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, String> {

    List<StockMovement> findByCarId(String carId);

    List<StockMovement> findByUserId(String userId);

    List<StockMovement> findByMovementTypeId(String movementTypeId);

    // Historique complet, du plus récent au plus ancien
    List<StockMovement> findAllByOrderByMovementDateDesc();

    // Historique d'une voiture, du plus récent au plus ancien
    List<StockMovement> findByCarIdOrderByMovementDateDesc(String carId);

    // Historique entre deux dates
    List<StockMovement> findByMovementDateBetweenOrderByMovementDateDesc(
            LocalDate dateDebut,
            LocalDate dateFin
    );
}
