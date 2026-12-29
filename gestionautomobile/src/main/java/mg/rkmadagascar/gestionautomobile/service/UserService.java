package mg.rkmadagascar.gestionautomobile.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
import mg.rkmadagascar.gestionautomobile.dto.UserRequest;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final PermissionService permissionService;

    @Transactional(readOnly = true)
    public List<User> findAll() {
        // Les comptes du personnel ne sont visibles que du Super Administrateur.
        return repository.findAll().stream()
                .filter(user -> SecurityUtils.isSuperAdmin() || isClient(user.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public User findById(String id) {
        return repository.findById(id)
                .filter(user -> SecurityUtils.isSuperAdmin() || isClient(user.getRole()))
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "User introuvable : " + id));
    }

    @Transactional
    public User create(UserRequest request) {
        if (isBlank(request.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        if (isBlank(request.roleId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le rôle est obligatoire");
        }
        String email = CredentialRules.normalizeEmail(request.email());
        CredentialRules.validatePassword(request.password());
        ensureEmailAvailable(email);

        User user = new User();
        user.setName(request.name().trim());
        user.setFirstName(request.firstName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setContact(request.contact());
        user.setCin(request.cin());
        user.setAddress(request.address());
        user.setRole(requireAssignableRole(request.roleId()));
        User saved = saveUser(user);
        if (RoleNames.STAFF.contains(RoleNames.of(saved.getRole()))) {
            permissionService.replace(saved, List.of());
        }
        return saved;
    }

    @Transactional
    public User update(String id, UserRequest request) {
        User user = findById(id);
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom ne peut pas être vide");
            }
            user.setName(request.name().trim());
        }
        if (request.firstName() != null) user.setFirstName(request.firstName());
        if (request.contact() != null) user.setContact(request.contact());
        if (request.cin() != null) user.setCin(request.cin());
        if (request.address() != null) user.setAddress(request.address());
        if (request.email() != null) {
            String email = CredentialRules.normalizeEmail(request.email());
            if (!email.equals(user.getEmail())) {
                ensureEmailAvailable(email);
                user.setEmail(email);
            }
        }
        if (request.password() != null) {
            CredentialRules.validatePassword(request.password());
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        if (request.roleId() != null) {
            changeRole(user, request.roleId());
        }
        return saveUser(user);
    }

    @Transactional
    public void delete(String id) {
        User user = findById(id);
        if (RoleNames.SUPER_ADMIN.equals(RoleNames.of(user.getRole()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le compte Super Administrateur ne peut pas être supprimé");
        }
        permissionService.deleteAll(id);
        repository.deleteById(id);
    }

    /**
     * Enregistre un client à l'agence (client direct). Seul le nom est obligatoire, avec un
     * téléphone ou un CIN pour le retrouver. L'email et le mot de passe sont facultatifs :
     * sans mot de passe, le client n'a pas d'accès au site. Un client déjà enregistré
     * (même email, même CIN, ou même nom et même téléphone) n'est jamais créé une deuxième fois.
     */
    @Transactional
    public User enregistrerClient(RegisterRequest request) {
        if (request == null || isBlank(request.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        if (isBlank(request.contact()) && isBlank(request.cin())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le téléphone ou le numéro de CIN est obligatoire");
        }
        checkLength(request.name(), 50, "Le nom");
        checkLength(request.firstName(), 50, "Le prénom");
        checkLength(request.contact(), 50, "Le téléphone");
        checkLength(request.cin(), 50, "Le numéro de CIN");
        checkLength(request.address(), 255, "L'adresse");

        String email = isBlank(request.email()) ? null : CredentialRules.normalizeEmail(request.email());
        if (email != null) {
            ensureEmailAvailable(email);
        }
        if (!isBlank(request.password())) {
            CredentialRules.validatePassword(request.password());
        }
        ensureNoDuplicateClient(request);

        Role roleClient = roleRepository.findByLibelleIgnoreCase("CLIENT")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Rôle CLIENT introuvable"));

        User user = new User();
        user.setName(request.name().trim());
        user.setFirstName(trimToNull(request.firstName()));
        user.setEmail(email);
        user.setPassword(isBlank(request.password()) ? null : passwordEncoder.encode(request.password()));
        user.setContact(trimToNull(request.contact()));
        user.setCin(trimToNull(request.cin()));
        user.setAddress(trimToNull(request.address()));
        user.setRole(roleClient);
        return saveUser(user);
    }

    private void ensureNoDuplicateClient(RegisterRequest request) {
        List<User> sameCin = isBlank(request.cin()) ? List.of()
                : repository.findByNormalizedCin(normalize(request.cin()));
        if (!sameCin.isEmpty()) {
            throw duplicateClient(sameCin.get(0), "ce numéro de CIN");
        }
        List<User> sameContact = isBlank(request.contact()) ? List.of()
                : repository.findByNormalizedContactAndName(
                        normalize(request.contact()), request.name().trim().toLowerCase(Locale.ROOT));
        if (!sameContact.isEmpty()) {
            throw duplicateClient(sameContact.get(0), "ce nom et ce téléphone");
        }
    }

    private static ResponseStatusException duplicateClient(User existing, String criterion) {
        String name = ((existing.getFirstName() == null ? "" : existing.getFirstName() + " ")
                + (existing.getName() == null ? "" : existing.getName())).trim();
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "Un client existe déjà avec " + criterion + " : " + name
                        + " — sélectionnez-le dans la liste des clients");
    }

    private static String normalize(String value) {
        return value.replace(" ", "").toLowerCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void checkLength(String value, int max, String label) {
        if (value != null && value.trim().length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    label + " ne doit pas dépasser " + max + " caractères");
        }
    }

    /** Le rôle du Super Administrateur est figé, y compris pour lui-même. */
    private void changeRole(User user, String roleId) {
        if (user.getRole().getId().equals(roleId)) {
            return;
        }
        if (RoleNames.SUPER_ADMIN.equals(RoleNames.of(user.getRole()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le rôle du Super Administrateur ne se modifie pas");
        }
        Set<String> permissions = permissionService.findPermissions(user);
        user.setRole(requireAssignableRole(roleId));
        if (RoleNames.STAFF.contains(RoleNames.of(user.getRole()))) {
            permissionService.replace(user, permissions);
        } else {
            permissionService.deleteAll(user.getId());
        }
    }

    /** Seul le Super Administrateur attribue un rôle du personnel ; personne n'attribue SUPER_ADMIN. */
    private Role requireAssignableRole(String roleId) {
        Role role = requireRole(roleId);
        if (RoleNames.SUPER_ADMIN.equals(RoleNames.of(role))
                || (!SecurityUtils.isSuperAdmin() && !isClient(role))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas attribuer ce rôle");
        }
        return role;
    }

    private static boolean isClient(Role role) {
        return RoleNames.CLIENT.equals(RoleNames.of(role));
    }

    private Role requireRole(String roleId) {
        return roleRepository.findById(roleId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rôle introuvable : " + roleId));
    }

    private void ensureEmailAvailable(String email) {
        if (repository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }
    }

    private User saveUser(User user) {
        if (user.getId() == null) {
            user.setId(String.format("USR%03d", repository.nextIdNumber()));
        }
        try {
            return repository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
