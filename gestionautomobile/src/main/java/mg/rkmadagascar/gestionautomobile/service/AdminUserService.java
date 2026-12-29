package mg.rkmadagascar.gestionautomobile.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AdminUserRequest;
import mg.rkmadagascar.gestionautomobile.dto.AdminUserResponse;
import mg.rkmadagascar.gestionautomobile.dto.UserRequest;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Gestion des comptes par le Super Administrateur (routes /api/admin/users, réservées par SecurityConfig).
 * La création et la modification passent par UserService, qui porte les règles communes et protège
 * le compte SUPER_ADMIN.
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserService userService;
    private final PermissionService permissionService;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> findAll() {
        Map<String, Set<String>> permissions = permissionService.findAllByUser();
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getId))
                .map(user -> toResponse(user, effective(user, permissions)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminUserResponse findById(String id) {
        return toResponse(userService.findById(id));
    }

    @Transactional
    public AdminUserResponse create(AdminUserRequest request) {
        Role role = requireStaffRole(request.role());
        User user = userService.create(new UserRequest(request.name(), request.firstName(), request.email(),
                request.password(), request.contact(), request.cin(), request.address(), role.getId()));
        permissionService.replace(user, request.permissions());
        return toResponse(user);
    }

    /** Le mot de passe ne change que par resetPassword, pour que l'opération soit tracée comme telle. */
    @Transactional
    public AdminUserResponse update(String id, AdminUserRequest request) {
        User current = userService.findById(id);
        boolean sameRole = request.role() == null
                || RoleNames.of(request.role()).equals(RoleNames.of(current.getRole()));
        String roleId = sameRole ? null : requireStaffRole(request.role()).getId();
        User user = userService.update(id, new UserRequest(request.name(), request.firstName(), request.email(),
                null, request.contact(), request.cin(), request.address(), roleId));
        if (request.permissions() != null && RoleNames.STAFF.contains(RoleNames.of(user.getRole()))) {
            permissionService.replace(user, request.permissions());
        }
        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse updatePermissions(String id, List<String> permissions) {
        User user = userService.findById(id);
        permissionService.replace(user, permissions);
        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse setActive(String id, boolean active) {
        User user = userService.findById(id);
        if (RoleNames.SUPER_ADMIN.equals(RoleNames.of(user.getRole()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le compte Super Administrateur ne peut pas être désactivé");
        }
        user.setActif(active);
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void resetPassword(String id, String password) {
        CredentialRules.validatePassword(password);
        userService.update(id, new UserRequest(null, null, null, password, null, null, null, null));
    }

    private Role requireStaffRole(String name) {
        String role = RoleNames.of(name);
        if (!RoleNames.STAFF.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le rôle doit être ADMIN, COMMERCIAL ou COMPTABLE");
        }
        return roleRepository.findByLibelleIgnoreCase(role).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Rôle introuvable : " + role));
    }

    private AdminUserResponse toResponse(User user) {
        return toResponse(user, permissionService.findPermissions(user));
    }

    private static Set<String> effective(User user, Map<String, Set<String>> stored) {
        String role = RoleNames.of(user.getRole());
        if (RoleNames.SUPER_ADMIN.equals(role)) {
            return PermissionService.allPermissions();
        }
        return RoleNames.STAFF.contains(role) ? stored.getOrDefault(user.getId(), Set.of()) : Set.of();
    }

    private static AdminUserResponse toResponse(User user, Set<String> permissions) {
        return new AdminUserResponse(user.getId(), user.getName(), user.getFirstName(), user.getEmail(),
                user.getContact(), user.getCin(), user.getAddress(), user.isActif(),
                RoleNames.of(user.getRole()), List.copyOf(permissions));
    }
}
