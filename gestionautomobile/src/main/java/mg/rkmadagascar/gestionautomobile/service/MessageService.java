
package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.dto.MessageRequest;
import mg.rkmadagascar.gestionautomobile.entity.Message;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.MessageRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {

    static final int MAX_MESSAGE_LENGTH = 2000;
    static final int MAX_MESSAGES_PER_HOUR = 20;

    private final MessageRepository repository;
    private final UserRepository userRepository;
    private final RateLimiter rateLimiter;

    // Récupérer tous les messages
    @Transactional(readOnly = true)
    public List<Message> findAll() {
        return repository.findAllByOrderByDateDesc();
    }

    // Récupérer les messages d'un utilisateur
    @Transactional(readOnly = true)
    public List<Message> findByUserId(String userId) {
        return repository.findByUserId(userId);
    }

    // Récupérer un message par son ID
    @Transactional(readOnly = true)
    public Message findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Message introuvable : " + id
                ));
    }

    // Créer un message
    @Transactional
    public Message create(Message entity) {
        entity.setId(null);
        return repository.save(entity);
    }

    // Modifier un message
    @Transactional
    public Message update(String id, Message entity) {
        findById(id);
        entity.setId(id);
        return repository.save(entity);
    }

    // Supprimer un message
    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    // Envoyer un message par l'utilisateur connecté
    @Transactional
    public Message sendMessage(MessageRequest request, String email) {

        if (request.getMessage() == null || request.getMessage().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le message est obligatoire"
            );
        }
        if (request.getMessage().trim().length() > MAX_MESSAGE_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le message ne peut pas dépasser " + MAX_MESSAGE_LENGTH + " caractères"
            );
        }
        rateLimiter.consumeOrThrow("message:user:" + email, MAX_MESSAGES_PER_HOUR, Duration.ofHours(1),
                "Trop de messages envoyés. Réessayez plus tard.");

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable"
                ));

        Message message = new Message();
        message.setMessage(request.getMessage().trim());
        message.setUser(user);

        return repository.save(message);
    }
}
