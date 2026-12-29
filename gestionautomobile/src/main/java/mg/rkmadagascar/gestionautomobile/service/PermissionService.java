package mg.rkmadagascar.gestionautomobile.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AuthResponse;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.entity.UserPermission;
import mg.rkmadagascar.gestionautomobile.repository.UserPermissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Permissions individuelles du personnel : lecture, règles de cohérence et enregistrement. */
@Service
@RequiredArgsConstructor
public class PermissionService {

    /** Permission → [module, action], pour toutes les permissions existantes. */
    private static final Map<String, UserPermission> ALL = new HashMap<>();
    /** Permission → autres permissions sans lesquelles l'écran correspondant ne fonctionne pas. */
    private static final Map<String, Set<String>> REQUIRED = new HashMap<>();
    /** Un commercial enregistre des clients pour ses réservations, ventes et paiements. */
    public static final Set<String> COMMERCIAL_REQUIRED = Set.of("UTILISATEURS_CONSULTER", "UTILISATEURS_CREER");

    static {
        for (AppModule module : AppModule.values()) {
            for (PermissionAction action : module.getActions()) {
                String permission = module.permission(action);
                ALL.put(permission, new UserPermission(null, module.name(), action.name()));
                Set<String> required = new TreeSet<>();
                if (action != PermissionAction.CONSULTER) {
                    required.add(module.permission(PermissionAction.CONSULTER));
                }
                // Les paiements et documents se consultent depuis la vente.
                if (module == AppModule.PAIEMENTS || module == AppModule.DOCUMENTS) {
                    required.add("VENTES_CONSULTER");
                }
                // Réserver ou vendre demande de choisir un client.
                if (permission.equals("RESERVATIONS_CREER") || permission.equals("VENTES_CREER")) {
                    required.add("UTILISATEURS_CONSULTER");
                }
                REQUIRED.put(permission, required);
            }
        }
    }

    private final UserPermissionRepository repository;

    public static Set<String> allPermissions() {
        return new TreeSet<>(ALL.keySet());
    }

    public static Map<String, Set<String>> requiredPermissions() {
        return Map.copyOf(REQUIRED);
    }

    /** Droits effectifs : tout pour le Super Administrateur, rien pour un client. */
    @Transactional(readOnly = true)
    public Set<String> findPermissions(User user) {
        String role = RoleNames.of(user.getRole());
        if (RoleNames.SUPER_ADMIN.equals(role)) {
            return allPermissions();
        }
        return RoleNames.STAFF.contains(role)
                ? toNames(repository.findByUserId(user.getId()))
                : Set.of();
    }

    /** Permissions enregistrées de tous les comptes, en une seule requête. */
    @Transactional(readOnly = true)
    public Map<String, Set<String>> findAllByUser() {
        return repository.findAll().stream().collect(Collectors.groupingBy(
                UserPermission::getUserId,
                Collectors.collectingAndThen(Collectors.toList(), PermissionService::toNames)));
    }

    /** Remplace les permissions d'un compte du personnel et ajoute celles qui sont indispensables. */
    @Transactional
    public Set<String> replace(User user, Collection<String> requested) {
        String role = RoleNames.of(user.getRole());
        if (!RoleNames.STAFF.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Les permissions ne s'appliquent qu'aux comptes ADMIN, COMMERCIAL et COMPTABLE");
        }
        Set<String> permissions = complete(role, requested == null ? List.of() : requested);
        List<UserPermission> current = repository.findByUserId(user.getId());
        repository.deleteAll(current.stream()
                .filter(permission -> !permissions.contains(toName(permission)))
                .toList());
        Set<String> kept = toNames(current);
        repository.saveAll(permissions.stream()
                .filter(permission -> !kept.contains(permission))
                .map(permission -> new UserPermission(user.getId(),
                        ALL.get(permission).getModule(), ALL.get(permission).getAction()))
                .toList());
        repository.flush();
        return permissions;
    }

    @Transactional
    public void deleteAll(String userId) {
        repository.deleteAll(repository.findByUserId(userId));
        repository.flush();
    }

    public AuthResponse.AuthUser toAuthUser(User user) {
        return new AuthResponse.AuthUser(
                user.getId(),
                user.getName(),
                user.getFirstName(),
                user.getEmail(),
                user.getContact(),
                user.getAddress(),
                new AuthResponse.RoleInfo(user.getRole().getId(), user.getRole().getLibelle()),
                List.copyOf(findPermissions(user)));
    }

    static Set<String> complete(String role, Collection<String> requested) {
        Set<String> result = new TreeSet<>();
        for (String permission : requested) {
            if (permission == null || !ALL.containsKey(permission)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Permission inconnue : " + permission);
            }
            add(permission, result);
        }
        if (RoleNames.COMMERCIAL.equals(role)) {
            COMMERCIAL_REQUIRED.forEach(permission -> add(permission, result));
        }
        return result;
    }

    private static void add(String permission, Set<String> result) {
        if (result.add(permission)) {
            REQUIRED.get(permission).forEach(required -> add(required, result));
        }
    }

    /** Une ligne dont le module ou l'action n'existe plus dans le code est ignorée. */
    private static Set<String> toNames(List<UserPermission> permissions) {
        return permissions.stream().map(PermissionService::toName).filter(ALL::containsKey)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String toName(UserPermission permission) {
        return permission.getModule() + "_" + permission.getAction();
    }
}
