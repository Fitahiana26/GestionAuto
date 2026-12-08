package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.service.CarService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fiches voitures complètes (prix d'achat, châssis, immatriculation) :
 * administrateurs uniquement, via la règle /api/admin/** de SecurityConfig.
 */
@Tag(name = "Véhicules (administration)", description = "Fiches complètes des véhicules, avec prix d'achat, châssis et immatriculation (administrateurs)")
@RestController
@RequestMapping("/api/admin/cars")
@RequiredArgsConstructor
public class AdminCarController {

    private final CarService service;

    @Operation(summary = "Lister les fiches complètes des véhicules",
            description = "Retourne tous les véhicules avec les données internes (prix d'achat, numéro de châssis, immatriculation). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des fiches complètes"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<Car> getAll() {
        return service.filterForCatalog(service.findAll());
    }

    @Operation(summary = "Consulter la fiche complète d'un véhicule",
            description = "Retourne un véhicule avec les données internes (prix d'achat, numéro de châssis, immatriculation). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fiche complète retournée"),
            @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public Car getById(@Parameter(description = "Identifiant du véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }
}
