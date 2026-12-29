package mg.rkmadagascar.gestionautomobile.service;

import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AdminCreateRequest;
import mg.rkmadagascar.gestionautomobile.dto.LoginRequest;
import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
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
public class AuthService {

    private static final String ROLE_CLIENT = "CLIENT";
    private static final String ROLE_ADMIN = "ADMIN";

    /** Au-delà de 5 échecs pour un même email en 15 min, le compte est bloqué 15 min. */
    static final int MAX_LOGIN_FAILURES_PER_EMAIL = 5;
    /** Au-delà de 20 échecs depuis une même IP en 15 min, l'IP est bloquée 15 min. */
    static final int MAX_LOGIN_FAILURES_PER_IP = 20;
    static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
    static final int MAX_REGISTRATIONS_PER_IP = 10;
    static final Duration REGISTRATION_WINDOW = Duration.ofHours(1);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;

    /** Hash factice : la réponse prend le même temps que l'email existe ou non. */
    private volatile String dummyPasswordHash;

    @Transactional
    public User register(RegisterRequest req, String clientIp) {
        rateLimiter.consumeOrThrow("register:ip:" + clientIp, MAX_REGISTRATIONS_PER_IP, REGISTRATION_WINDOW,
                "Trop d'inscriptions depuis cette adresse. Réessayez plus tard.");
        if (isBlank(req.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        String email = CredentialRules.normalizeEmail(req.email());
        CredentialRules.validatePassword(req.password());
        ensureEmailAvailable(email);

        // Rôle automatique : CLIENT (créé s'il n'existe pas encore)
        Role client = roleRepository.findByLibelleIgnoreCase(ROLE_CLIENT).orElseGet(() -> {
            Role r = new Role();
            r.setLibelle(ROLE_CLIENT);
            return roleRepository.save(r);
        });

        User user = new User();
        user.setName(req.name().trim());
        user.setFirstName(req.firstName());
        user.setEmail(email);
        user.setContact(req.contact());
        user.setAddress(req.address());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setRole(client);
        return saveNewUser(user);
    }

    @Transactional
    public User createAdministrator(AdminCreateRequest req) {
        if (isBlank(req.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire");
        }
        String email = CredentialRules.normalizeEmail(req.email());
        CredentialRules.validatePassword(req.password());
        ensureEmailAvailable(email);

        Role admin = roleRepository.findByLibelleIgnoreCase(ROLE_ADMIN).orElseGet(() -> {
            Role role = new Role();
            role.setLibelle(ROLE_ADMIN);
            return roleRepository.save(role);
        });

        User user = new User();
        user.setName(req.name().trim());
        user.setFirstName(req.firstName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setContact(req.contact());
        user.setAddress(req.address());
        user.setRole(admin);
        return saveNewUser(user);
    }

    @Transactional
    public User login(LoginRequest req, String clientIp) {
        if (isBlank(req.email()) || isBlank(req.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email et mot de passe obligatoires");
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String emailKey = "login:email:" + email;
        String ipKey = "login:ip:" + clientIp;
        if (rateLimiter.isBlocked(emailKey, MAX_LOGIN_FAILURES_PER_EMAIL, LOGIN_WINDOW)
                || rateLimiter.isBlocked(ipKey, MAX_LOGIN_FAILURES_PER_IP, LOGIN_WINDOW)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Trop de tentatives de connexion. Réessayez dans 15 minutes.");
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            // Même calcul BCrypt que pour un vrai compte : on ne peut pas deviner
            // à la durée de la réponse si un email est inscrit.
            passwordEncoder.matches(req.password(), dummyPasswordHash());
        }
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            rateLimiter.record(emailKey, LOGIN_WINDOW);
            rateLimiter.record(ipKey, LOGIN_WINDOW);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        }

        // Vérifié après le mot de passe : un inconnu ne peut pas savoir qu'un compte est désactivé.
        if (!user.isActif()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Ce compte est désactivé. Contactez l'administrateur.");
        }

        rateLimiter.reset(emailKey);
        if (passwordEncoder.upgradeEncoding(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(req.password()));
            userRepository.save(user);
        }
        return user;
    }

    public User getCurrentUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private void ensureEmailAvailable(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }
    }

    /** L'index unique sur l'email tranche les inscriptions simultanées : la seconde reçoit 409. */
    private User saveNewUser(User user) {
        user.setId(String.format("USR%03d", userRepository.nextIdNumber()));
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }
    }

    private String dummyPasswordHash() {
        String hash = dummyPasswordHash;
        if (hash == null) {
            hash = passwordEncoder.encode(UUID.randomUUID().toString());
            dummyPasswordHash = hash;
        }
        return hash;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
