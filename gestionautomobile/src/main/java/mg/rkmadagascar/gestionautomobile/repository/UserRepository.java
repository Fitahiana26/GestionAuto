package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    @Query(value = "SELECT nextval('user_id_seq')", nativeQuery = true)
    long nextIdNumber();

    List<User> findByRoleId(String roleId);
    Optional<User> findByEmail(String email);        // ← à ajouter
    boolean existsByEmail(String email);
}
