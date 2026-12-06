package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.MouvementReservation;
import mg.rkmadagascar.gestionautomobile.service.MouvementReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Mouvements de réservation", description = "Gestion des types de mouvement de réservation")
@RestController
@RequestMapping("/api/mouvement-reservations")
@RequiredArgsConstructor
public class MouvementReservationController {

    private final MouvementReservationService service;

    @Operation(summary = "Lister les mouvements de réservation",
            description = "Retourne la liste complète des mouvements de réservation. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @GetMapping
    public List<MouvementReservation> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un mouvement de réservation",
            description = "Retourne un mouvement de réservation à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mouvement de réservation retourné"),
            @ApiResponse(responseCode = "404", description = "Mouvement de réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @GetMapping("/{id}")
    public MouvementReservation getById(@Parameter(description = "Identifiant du mouvement de réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un mouvement de réservation",
            description = "Crée un mouvement de réservation. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mouvement de réservation créé"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<MouvementReservation> create(@RequestBody MouvementReservation entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un mouvement de réservation",
            description = "Remplace les données du mouvement de réservation existant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mouvement de réservation mis à jour"),
            @ApiResponse(responseCode = "404", description = "Mouvement de réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public MouvementReservation update(@Parameter(description = "Identifiant du mouvement de réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody MouvementReservation entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un mouvement de réservation",
            description = "Supprime définitivement un mouvement de réservation à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Mouvement de réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du mouvement de réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
