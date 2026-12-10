package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.User;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepository extends JpaRepository<Role, String> {
    Optional<Role> findByLibelle(String libelle);

    /**
     * Premier rôle portant ce libellé (casse ignorée). Certaines bases contiennent le même rôle
     * en double ("client" et "CLIENT") : une recherche "un seul résultat" lèverait une erreur 500.
     */
    Optional<Role> findFirstByLibelleIgnoreCaseOrderByIdAsc(String libelle);

    default Optional<Role> findByLibelleIgnoreCase(String libelle) {
        return findFirstByLibelleIgnoreCaseOrderByIdAsc(libelle);
    }
}
