package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.service.FuelTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Types de carburant", description = "Gestion des types de carburant")
@RestController
@RequestMapping("/api/fuel-types")
@RequiredArgsConstructor
public class FuelTypeController {

    private final FuelTypeService service;

    @Operation(summary = "Lister les types de carburant",
            description = "Retourne la liste complète des types de carburant. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée")
    })
    @SecurityRequirements
    @GetMapping
    public List<FuelType> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un type de carburant",
            description = "Retourne un type de carburant à partir de son identifiant. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Type de carburant retourné"),
            @ApiResponse(responseCode = "404", description = "Type de carburant introuvable", content = @Content)
    })
    @SecurityRequirements
    @GetMapping("/{id}")
    public FuelType getById(@Parameter(description = "Identifiant du type de carburant", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un type de carburant",
            description = "Crée un type de carburant. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Type de carburant créé"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<FuelType> create(@RequestBody FuelType entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un type de carburant",
            description = "Remplace les données du type de carburant existant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Type de carburant mis à jour"),
            @ApiResponse(responseCode = "404", description = "Type de carburant introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public FuelType update(@Parameter(description = "Identifiant du type de carburant", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody FuelType entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un type de carburant",
            description = "Supprime définitivement un type de carburant à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Type de carburant introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du type de carburant", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
