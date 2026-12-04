package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.dto.UpdateCarPowerRequest;
import mg.rkmadagascar.gestionautomobile.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import mg.rkmadagascar.gestionautomobile.dto.CarSearchRequest;
import mg.rkmadagascar.gestionautomobile.dto.PublicCarResponse;
import mg.rkmadagascar.gestionautomobile.service.StatusService;

import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@Tag(name = "Véhicules", description = "Catalogue des véhicules : consultation publique, recherche, tri et gestion (ADMIN)")
@RestController
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarController {

    private final CarService service;
    private final StatusService statusService;

    @Operation(summary = "Lister les véhicules",
            description = "Retourne tous les véhicules du catalogue. Accès public : les données internes (prix d'achat, numéro de châssis, immatriculation) ne sont pas exposées, la fiche complète est sur /api/admin/cars.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des véhicules")
    })
    // Les lectures sont publiques : elles renvoient PublicCarResponse, sans données internes.
    // Fiche complète pour l'admin : GET /api/admin/cars

    @GetMapping
    public List<PublicCarResponse> getAll() {
        return toPublic(service.findAll());
    }

    @Operation(summary = "Consulter un véhicule",
            description = "Retourne un véhicule à partir de son identifiant. Accès public : les données internes (prix d'achat, numéro de châssis, immatriculation) ne sont pas exposées, la fiche complète est sur /api/admin/cars.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Véhicule retourné"),
            @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content)
    })
    @GetMapping("/{id}")
    public PublicCarResponse getById(@Parameter(description = "Identifiant du véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return PublicCarResponse.from(service.findById(id));
    }

    @Operation(summary = "Créer un véhicule",
            description = "Ajoute un véhicule au catalogue. La catégorie, le type de carburant, la marque et le statut sont obligatoires. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Véhicule créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Car> create(@RequestBody Car entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un véhicule",
            description = "Remplace les données d'un véhicule existant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Véhicule mis à jour"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public Car update(@Parameter(description = "Identifiant du véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Car entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Changer le statut d'un véhicule",
            description = "Modifie uniquement le statut d'un véhicule. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut mis à jour"),
            @ApiResponse(responseCode = "404", description = "Véhicule ou statut introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PatchMapping("/{carId}/status")
    public Car updateStatus(
            @Parameter(description = "Identifiant du véhicule") @PathVariable("carId") String carId,
            @Parameter(description = "Identifiant du nouveau statut") @RequestParam("statusId") String statusId) {
        return service.updateStatus(carId, statusId);
    }

    @PatchMapping("/{carId}/puissance")
    public Car updatePower(
            @PathVariable String carId,
            @Valid @RequestBody UpdateCarPowerRequest request) {
        return service.updatePower(carId, request.puissance());
    }

    @Operation(summary = "Supprimer un véhicule",
            description = "Supprime définitivement un véhicule. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Véhicule supprimé"),
            @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    

    @Operation(summary = "Rechercher des véhicules",
            description = "Recherche multicritère : tous les filtres sont optionnels et se cumulent. Accès public : les données internes (prix d'achat, numéro de châssis, immatriculation) ne sont pas exposées, la fiche complète est sur /api/admin/cars.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Véhicules correspondant aux critères")
    })
@GetMapping("/search")
public List<PublicCarResponse> searchCars(
        @Parameter(description = "Mot-clé recherché (nom, modèle, description...)") @RequestParam(required = false) String keyword,
        @Parameter(description = "Modèle exact") @RequestParam(required = false) String model,
        @Parameter(description = "Identifiant de la marque") @RequestParam(required = false) String brandId,
        @Parameter(description = "Identifiant de la catégorie") @RequestParam(required = false) String categoryId,
        @Parameter(description = "Identifiant du type de carburant") @RequestParam(required = false) String fuelTypeId,
        @Parameter(description = "Identifiant du statut") @RequestParam(required = false) String statusId,
        @Parameter(description = "Couleur") @RequestParam(required = false) String color,
        @Parameter(description = "Année minimale") @RequestParam(required = false) Integer minYear,
        @Parameter(description = "Année maximale") @RequestParam(required = false) Integer maxYear,
        @Parameter(description = "Prix minimum") @RequestParam(required = false) BigDecimal minPrice,
        @Parameter(description = "Prix maximum") @RequestParam(required = false) BigDecimal maxPrice,
        @Parameter(description = "Kilométrage minimum") @RequestParam(required = false) BigDecimal minMileage,
        @Parameter(description = "Kilométrage maximum") @RequestParam(required = false) BigDecimal maxMileage
) {
    return toPublic(service.searchCars(
            keyword, model, brandId, categoryId,
            fuelTypeId, statusId, color,
            minYear, maxYear, minPrice, maxPrice,
            minMileage, maxMileage
    ));
}



    @Operation(summary = "Top 5 des meilleures ventes",
            description = "Retourne les 5 véhicules les plus vendus. Accès public : les données internes (prix d'achat, numéro de châssis, immatriculation) ne sont pas exposées, la fiche complète est sur /api/admin/cars.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cinq véhicules les plus vendus")
    })
@GetMapping("/top-5-best-selling")
public List<PublicCarResponse> getTop5BestSellingCars() {
    return toPublic(service.getTop5BestSellingCars());
}

    @Operation(summary = "Véhicules récents",
            description = "Retourne les véhicules ajoutés le plus récemment. Accès public : les données internes (prix d'achat, numéro de châssis, immatriculation) ne sont pas exposées, la fiche complète est sur /api/admin/cars.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Véhicules récents")
    })
@GetMapping ("/recent")
public List<PublicCarResponse> getVoituresRecentes() {
    return toPublic(service.getVoituresRecentes());
}

    @Operation(summary = "Trier les véhicules",
            description = "Retourne le catalogue trié selon le critère demandé. Accès public : les données internes (prix d'achat, numéro de châssis, immatriculation) ne sont pas exposées, la fiche complète est sur /api/admin/cars.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Véhicules triés"),
            @ApiResponse(responseCode = "400", description = "Critère de tri inconnu", content = @Content)
    })
@GetMapping("/sort")
public List<PublicCarResponse> sortCars(
        @Parameter(description = "Critère de tri", example = "recent") @RequestParam(defaultValue = "recent") String sort) {
    return toPublic(service.sortCars(sort));
}

private List<PublicCarResponse> toPublic(List<Car> cars) {
    return service.filterForCatalog(cars).stream()
            .map(PublicCarResponse::from)
            .toList();
}

}
