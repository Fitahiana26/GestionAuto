package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;


import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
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
    public User create(User entity) {
        entity.setId(null);
        return repository.save(entity);
    }

    @Transactional
    public User update(String id, User entity) {
        findById(id);
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    @Transactional
public User enregistrerClient(RegisterRequest request) {

    // Vérifier si l'email existe déjà
    if (userRepository.findByEmail(request.email()).isPresent()) {
        throw new RuntimeException("Cet email est déjà utilisé");
    }

    // Récupérer le rôle CLIENT
    Role roleClient = roleRepository.findByLibelleIgnoreCase("CLIENT")
            .orElseThrow(() ->
                    new RuntimeException("Rôle CLIENT introuvable"));

    // Créer le client
    User user = new User();

    user.setName(request.name());
    user.setFirstName(request.firstName());
    user.setEmail(request.email());
    user.setPassword(passwordEncoder.encode(request.password()));
    user.setContact(request.contact());
    user.setCin(request.cin());
    user.setAddress(request.address());
    user.setRole(roleClient);

    return repository.save(user);
}
}
