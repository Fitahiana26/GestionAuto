package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import mg.rkmadagascar.gestionautomobile.entity.CarMedia;
import mg.rkmadagascar.gestionautomobile.service.CarMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Médias des véhicules", description = "Photos et médias rattachés aux véhicules")
@RestController
@RequestMapping("/api/car-medias")
@RequiredArgsConstructor
public class CarMediaController {

    private final CarMediaService service;

    @Operation(summary = "Lister les médias des véhicules",
            description = "Retourne tous les médias de tous les véhicules. Accès public.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des médias")
    })
    @GetMapping
    public List<CarMedia> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un média de véhicule",
            description = "Retourne un média à partir de son identifiant. Accès public.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Média retourné"),
            @ApiResponse(responseCode = "404", description = "Média de véhicule introuvable", content = @Content)
    })
    @GetMapping("/{id}")
    public CarMedia getById(@Parameter(description = "Identifiant du média", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Lister les médias d'un véhicule",
            description = "Retourne les médias rattachés à un véhicule donné. Accès public.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Médias du véhicule")
    })
    @GetMapping("/car/{carId}")
    public List<CarMedia> getByCarId(@Parameter(description = "Identifiant du véhicule") @PathVariable String carId) {
        return service.findByCarId(carId);
    }

    @Operation(summary = "Ajouter un média à un véhicule",
            description = "Crée un média rattaché à un véhicule. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Média créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    public ResponseEntity<CarMedia> create(@RequestBody CarMedia entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un média de véhicule",
            description = "Remplace un média existant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Média mis à jour"),
            @ApiResponse(responseCode = "404", description = "Média de véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public CarMedia update(@Parameter(description = "Identifiant du média", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody CarMedia entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un média de véhicule",
            description = "Supprime définitivement un média. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Média supprimé"),
            @ApiResponse(responseCode = "404", description = "Média de véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du média", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
