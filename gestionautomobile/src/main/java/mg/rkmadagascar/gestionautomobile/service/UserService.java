package mg.rkmadagascar.gestionautomobile.service;

import java.util.List;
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

    @Transactional
    public User enregistrerClient(RegisterRequest request) {
        if (isBlank(request.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        String email = CredentialRules.normalizeEmail(request.email());
        CredentialRules.validatePassword(request.password());
        ensureEmailAvailable(email);

        Role roleClient = roleRepository.findByLibelleIgnoreCase("CLIENT")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Rôle CLIENT introuvable"));

        User user = new User();
        user.setName(request.name().trim());
        user.setFirstName(request.firstName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setContact(request.contact());
        user.setCin(request.cin());
        user.setAddress(request.address());
        user.setRole(roleClient);
        return saveUser(user);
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
