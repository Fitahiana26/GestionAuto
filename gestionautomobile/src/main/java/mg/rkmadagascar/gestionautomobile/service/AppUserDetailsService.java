package mg.rkmadagascar.gestionautomobile.service;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PermissionService permissionService;

    @Override
    public UserDetails loadUserByUsername(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));
        // Relu à chaque requête : un changement de rôle, de permission ou de statut s'applique aussitôt.
        List<String> authorities = new ArrayList<>(permissionService.findPermissions(user));
        authorities.add("ROLE_" + RoleNames.of(user.getRole()));

        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
                .password(user.getPassword())
                .authorities(authorities.toArray(String[]::new))
                .disabled(!user.isActif())
                .build();
    }
}
