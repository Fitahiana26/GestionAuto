
package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.dto.MessageRequest;
import mg.rkmadagascar.gestionautomobile.entity.Message;
import mg.rkmadagascar.gestionautomobile.service.MessageService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService service;

    // Récupérer tous les messages
    @GetMapping
    public List<Message> getAll() {
        return service.findAll();
    }

    // Récupérer les messages d'un utilisateur
    @GetMapping("/user/{userId}")
    public List<Message> getByUserId(@PathVariable String userId) {
        return service.findByUserId(userId);
    }

    // Récupérer un message par son ID
    @GetMapping("/{id}")
    public Message getById(@PathVariable String id) {
        return service.findById(id);
    }

    // Modifier un message
    @PutMapping("/{id}")
    public Message update(
            @PathVariable String id,
            @RequestBody Message entity) {
        return service.update(id, entity);
    }

    // Supprimer un message
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // Envoyer un message par l'utilisateur connecté
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Message sendMessage(
            @RequestBody MessageRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        return service.sendMessage(
                request,
                userDetails.getUsername()
        );
    }
}
