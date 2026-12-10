package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    /** Clients ayant ce numéro de CIN, comparé sans espaces ni casse (détection des doublons). */
    @Query("SELECT u FROM User u WHERE u.cin IS NOT NULL"
            + " AND LOWER(REPLACE(u.cin, ' ', '')) = :normalizedCin")
    List<User> findByNormalizedCin(@Param("normalizedCin") String normalizedCin);

    /** Utilisateurs ayant ce nom et ce téléphone, comparés sans espaces ni casse (détection des doublons). */
    @Query("SELECT u FROM User u WHERE u.contact IS NOT NULL AND u.name IS NOT NULL"
            + " AND LOWER(REPLACE(u.contact, ' ', '')) = :normalizedContact"
            + " AND LOWER(TRIM(u.name)) = :normalizedName")
    List<User> findByNormalizedContactAndName(@Param("normalizedContact") String normalizedContact,
            @Param("normalizedName") String normalizedName);
}
