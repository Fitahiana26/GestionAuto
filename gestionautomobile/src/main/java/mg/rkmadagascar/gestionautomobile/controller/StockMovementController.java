package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import mg.rkmadagascar.gestionautomobile.entity.StockMovement;
import mg.rkmadagascar.gestionautomobile.service.StockMovementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Mouvements de stock", description = "Entrées et sorties de véhicules du stock (administrateurs)")
@RestController
@RequestMapping("/api/stock-movements")
@RequiredArgsConstructor
public class StockMovementController {

    private final StockMovementService service;

    @Operation(summary = "Lister les mouvements de stock",
            description = "Retourne tous les mouvements de stock. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des mouvements"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<StockMovement> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un mouvement de stock",
            description = "Retourne un mouvement à partir de son identifiant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mouvement retourné"),
            @ApiResponse(responseCode = "404", description = "Mouvement de stock introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public StockMovement getById(@Parameter(description = "Identifiant du mouvement de stock", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Enregistrer un mouvement de stock",
            description = "Crée un mouvement d'entrée ou de sortie pour un véhicule. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mouvement créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    public ResponseEntity<StockMovement> create(@RequestBody StockMovement entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un mouvement de stock",
            description = "Remplace les données d'un mouvement. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mouvement mis à jour"),
            @ApiResponse(responseCode = "404", description = "Mouvement de stock introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public StockMovement update(@Parameter(description = "Identifiant du mouvement de stock", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody StockMovement entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un mouvement de stock",
            description = "Supprime définitivement un mouvement. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mouvement supprimé"),
            @ApiResponse(responseCode = "404", description = "Mouvement de stock introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du mouvement de stock", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // Historique complet
    @Operation(summary = "Historique complet du stock",
            description = "Retourne l'historique de tous les mouvements. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historique des mouvements"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@GetMapping("/historique")
public List<StockMovement> getHistorique() {
    return service.findHistorique();
}

// Entrées
    @Operation(summary = "Lister les entrées de stock",
            description = "Retourne uniquement les mouvements d'entrée. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Entrées de stock"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@GetMapping("/entrees")
public List<StockMovement> getEntrees() {
    return service.findEntrees();
}

// Sorties
    @Operation(summary = "Lister les sorties de stock",
            description = "Retourne uniquement les mouvements de sortie. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sorties de stock"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@GetMapping("/sorties")
public List<StockMovement> getSorties() {
    return service.findSorties();
}

// Historique d'une voiture
    @Operation(summary = "Historique d'un véhicule",
            description = "Retourne les mouvements de stock d'un véhicule. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historique du véhicule"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@GetMapping("/car/{carId}")
public List<StockMovement> getHistoriqueByCar(
        @Parameter(description = "Identifiant du véhicule") @PathVariable String carId) {
    return service.findHistoriqueByCar(carId);
}

// Historique par période
    @Operation(summary = "Historique par période",
            description = "Retourne les mouvements compris entre deux dates. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mouvements de la période"),
            @ApiResponse(responseCode = "400", description = "Dates manquantes ou invalides", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@GetMapping("/periode")
public List<StockMovement> getHistoriqueByPeriode(
        @Parameter(description = "Date de début (AAAA-MM-JJ)", example = "2025-01-01") @RequestParam LocalDate dateDebut,
        @Parameter(description = "Date de fin (AAAA-MM-JJ)", example = "2025-12-31") @RequestParam LocalDate dateFin) {
    return service.findHistoriqueByPeriode(dateDebut, dateFin);
}
}
