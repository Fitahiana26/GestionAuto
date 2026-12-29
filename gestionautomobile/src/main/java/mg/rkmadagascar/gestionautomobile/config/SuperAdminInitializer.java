package mg.rkmadagascar.gestionautomobile.config;

import java.util.List;
import java.util.Locale;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import mg.rkmadagascar.gestionautomobile.service.CredentialRules;
import mg.rkmadagascar.gestionautomobile.service.PermissionService;
import mg.rkmadagascar.gestionautomobile.service.RoleNames;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mise en place des accès au démarrage. Ne fait plus rien dès qu'un SUPER_ADMIN existe :
 * son email et son mot de passe se changent ensuite dans l'application.
 */
@Component
public class SuperAdminInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(SuperAdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionService permissionService;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public SuperAdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PermissionService permissionService,
            PasswordEncoder passwordEncoder,
            @Value("${app.super-admin.email}") String email,
            @Value("${app.super-admin.password:}") String password) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionService = permissionService;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role superAdmin = findOrCreateRole(RoleNames.SUPER_ADMIN);
        findOrCreateRole(RoleNames.CLIENT);
        RoleNames.STAFF.forEach(this::findOrCreateRole);

        List<User> users = userRepository.findAll();
        if (users.stream().anyMatch(user -> RoleNames.SUPER_ADMIN.equals(RoleNames.of(user.getRole())))) {
            return;
        }

        // Les ADMIN d'avant les permissions gardent leurs accès ; le Super Administrateur les réduira.
        users.stream()
                .filter(user -> RoleNames.ADMIN.equals(RoleNames.of(user.getRole())))
                .filter(user -> permissionService.findPermissions(user).isEmpty())
                .forEach(user -> permissionService.replace(user, PermissionService.allPermissions()));

        createSuperAdmin(superAdmin);
    }

    private void createSuperAdmin(Role superAdmin) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            // L'inscription est publique : un compte client portant cet email n'est jamais promu.
            if (!RoleNames.ADMIN.equals(RoleNames.of(user.getRole()))) {
                LOG.error("SUPER_ADMIN non créé : {} existe déjà et n'est pas un compte ADMIN", email);
                return;
            }
            user.setRole(superAdmin);
            userRepository.save(user);
            permissionService.deleteAll(user.getId());
            LOG.info("Le compte {} est maintenant SUPER_ADMIN", email);
            return;
        }
        if (password.isBlank()) {
            LOG.warn("Aucun SUPER_ADMIN : définissez SUPER_ADMIN_PASSWORD puis redémarrez pour créer {}", email);
            return;
        }
        CredentialRules.validatePassword(password);
        user = new User();
        user.setId(String.format("USR%03d", userRepository.nextIdNumber()));
        user.setName("Super Admin");
        user.setEmail(CredentialRules.normalizeEmail(email));
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(superAdmin);
        userRepository.save(user);
        LOG.info("Compte SUPER_ADMIN créé : {}", email);
    }

    private Role findOrCreateRole(String libelle) {
        return roleRepository.findByLibelleIgnoreCase(libelle).orElseGet(() -> {
            Role role = new Role();
            role.setLibelle(libelle);
            return roleRepository.save(role);
        });
    }
}
