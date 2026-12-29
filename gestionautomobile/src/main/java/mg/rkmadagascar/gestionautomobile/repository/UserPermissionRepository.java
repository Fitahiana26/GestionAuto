package mg.rkmadagascar.gestionautomobile.repository;

import java.util.List;
import mg.rkmadagascar.gestionautomobile.entity.UserPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserPermissionRepository extends JpaRepository<UserPermission, UserPermission.Key> {

    List<UserPermission> findByUserId(String userId);
}
