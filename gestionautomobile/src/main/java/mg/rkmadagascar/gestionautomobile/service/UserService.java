package mg.rkmadagascar.gestionautomobile.service;

import java.util.List;
import java.util.Locale;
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

    @Transactional(readOnly = true)
    public List<User> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public User findById(String id) {
        return repository.findById(id).orElseThrow(() ->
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
        user.setRole(requireRole(request.roleId()));
        return saveUser(user);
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
            user.setRole(requireRole(request.roleId()));
        }
        return saveUser(user);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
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
