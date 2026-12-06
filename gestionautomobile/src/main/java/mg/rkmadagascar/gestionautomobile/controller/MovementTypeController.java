package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.MovementType;
import mg.rkmadagascar.gestionautomobile.service.MovementTypeService;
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

@Tag(name = "Types de mouvement de stock", description = "Gestion des types de mouvement de stock")
@RestController
@RequestMapping("/api/movement-types")
@RequiredArgsConstructor
public class MovementTypeController {

    private final MovementTypeService service;

    @Operation(summary = "Lister les types de mouvement de stock",
            description = "Retourne la liste complète des types de mouvement de stock. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @GetMapping
    public List<MovementType> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un type de mouvement de stock",
            description = "Retourne un type de mouvement de stock à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Type de mouvement de stock retourné"),
            @ApiResponse(responseCode = "404", description = "Type de mouvement de stock introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @GetMapping("/{id}")
    public MovementType getById(@Parameter(description = "Identifiant du type de mouvement de stock", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un type de mouvement de stock",
            description = "Crée un type de mouvement de stock. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Type de mouvement de stock créé"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<MovementType> create(@RequestBody MovementType entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un type de mouvement de stock",
            description = "Remplace les données du type de mouvement de stock existant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Type de mouvement de stock mis à jour"),
            @ApiResponse(responseCode = "404", description = "Type de mouvement de stock introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public MovementType update(@Parameter(description = "Identifiant du type de mouvement de stock", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody MovementType entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un type de mouvement de stock",
            description = "Supprime définitivement un type de mouvement de stock à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Type de mouvement de stock introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du type de mouvement de stock", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
