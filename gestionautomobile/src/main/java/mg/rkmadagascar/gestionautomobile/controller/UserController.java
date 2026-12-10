package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
import mg.rkmadagascar.gestionautomobile.dto.UserRequest;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@Tag(name = "Utilisateurs", description = "Gestion des comptes utilisateurs (administrateurs)")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService service;

    @Operation(summary = "Lister les utilisateurs",
            description = "Retourne tous les utilisateurs. Le mot de passe n'est jamais retourné. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des utilisateurs"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<User> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un utilisateur",
            description = "Retourne un utilisateur à partir de son identifiant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Utilisateur retourné"),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public User getById(@Parameter(description = "Identifiant de l'utilisateur", example = "USR001") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un utilisateur",
            description = "Crée un utilisateur avec le rôle indiqué par roleId. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Utilisateur créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    public ResponseEntity<User> create(@RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @Operation(summary = "Modifier un utilisateur",
            description = "Modifie un utilisateur : un champ absent conserve sa valeur actuelle, et le mot de passe n'est changé que s'il est fourni. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Utilisateur mis à jour"),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public User update(@Parameter(description = "Identifiant de l'utilisateur", example = "USR001") @PathVariable String id, @RequestBody UserRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Supprimer un utilisateur",
            description = "Supprime définitivement un utilisateur. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Utilisateur supprimé"),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant de l'utilisateur", example = "USR001") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Enregistrer un client",
            description = "Enregistre un client venu à l'agence (rôle CLIENT). Nom obligatoire, avec un téléphone ou un CIN ; "
                    + "email et mot de passe facultatifs (sans mot de passe, pas d'accès au site). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Client enregistré"),
            @ApiResponse(responseCode = "400", description = "Nom manquant, ni téléphone ni CIN, ou champ invalide", content = @Content),
            @ApiResponse(responseCode = "409", description = "Client déjà enregistré (email, CIN, ou nom et téléphone identiques)", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping("/clients")
    public ResponseEntity<User> enregistrerClient(@RequestBody RegisterRequest request) {
        return ResponseEntity.ok(service.enregistrerClient(request));
    }
}
