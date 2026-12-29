package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository repository;

    @Transactional(readOnly = true)
    public List<Role> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Role findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Role introuvable : " + id));
    }

    @Transactional
    public Role create(Role entity) {
        if (RoleNames.isSystemRole(entity.getLibelle())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce rôle existe déjà");
        }
        entity.setId(null);
        return repository.save(entity);
    }

    @Transactional
    public Role update(String id, Role entity) {
        ensureNotSystemRole(findById(id));
        if (RoleNames.isSystemRole(entity.getLibelle())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce nom de rôle est réservé");
        }
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        ensureNotSystemRole(findById(id));
        repository.deleteById(id);
    }

    /** Renommer CLIENT en ADMIN donnerait des droits à tous les clients. */
    private static void ensureNotSystemRole(Role role) {
        if (RoleNames.isSystemRole(role.getLibelle())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le rôle " + role.getLibelle() + " est utilisé par l'application : il ne se modifie pas");
        }
    }
}
