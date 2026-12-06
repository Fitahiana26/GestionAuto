
package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Messages", description = "Messages envoyés par les clients et consultés par les administrateurs")
@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService service;

    // Récupérer tous les messages
    @Operation(summary = "Lister les messages",
            description = "Retourne tous les messages. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des messages"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<Message> getAll() {
        return service.findAll();
    }

    // Récupérer les messages d'un utilisateur
    @Operation(summary = "Lister les messages d'un utilisateur",
            description = "Retourne les messages envoyés par un utilisateur donné. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Messages de l'utilisateur"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/user/{userId}")
    public List<Message> getByUserId(@Parameter(description = "Identifiant de l'utilisateur") @PathVariable String userId) {
        return service.findByUserId(userId);
    }

    // Récupérer un message par son ID
    @Operation(summary = "Consulter un message",
            description = "Retourne un message à partir de son identifiant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Message retourné"),
            @ApiResponse(responseCode = "404", description = "Message introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public Message getById(@Parameter(description = "Identifiant du message", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    // Modifier un message
    @Operation(summary = "Modifier un message",
            description = "Remplace le contenu d'un message. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Message mis à jour"),
            @ApiResponse(responseCode = "404", description = "Message introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public Message update(
            @Parameter(description = "Identifiant du message", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id,
            @RequestBody Message entity) {
        return service.update(id, entity);
    }

    // Supprimer un message
    @Operation(summary = "Supprimer un message",
            description = "Supprime définitivement un message. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Message supprimé"),
            @ApiResponse(responseCode = "404", description = "Message introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du message", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // Envoyer un message par l'utilisateur connecté
    @Operation(summary = "Envoyer un message",
            description = "Enregistre un message envoyé par le client connecté. Réservé aux utilisateurs ayant le rôle CLIENT.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Message envoyé"),
            @ApiResponse(responseCode = "400", description = "Message vide ou invalide", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Message sendMessage(
            @RequestBody MessageRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails) {

        return service.sendMessage(
                request,
                userDetails.getUsername()
        );
    }
}
