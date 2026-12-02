package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.MovementType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface MovementTypeRepository extends JpaRepository<MovementType, String>{

Optional<MovementType> findByMovementTypeIgnoreCase(String movementType);
}
