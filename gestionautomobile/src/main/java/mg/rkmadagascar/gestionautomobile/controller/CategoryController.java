package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.Category;
import mg.rkmadagascar.gestionautomobile.service.CategoryService;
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

@Tag(name = "Catégories", description = "Gestion des catégories de véhicules")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService service;

    @Operation(summary = "Lister les catégories de véhicules",
            description = "Retourne la liste complète des catégories de véhicules. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée")
    })
    @SecurityRequirements
    @GetMapping
    public List<Category> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter une catégorie de véhicule",
            description = "Retourne une catégorie de véhicule à partir de son identifiant. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Catégorie de véhicule retournée"),
            @ApiResponse(responseCode = "404", description = "Catégorie de véhicule introuvable", content = @Content)
    })
    @SecurityRequirements
    @GetMapping("/{id}")
    public Category getById(@Parameter(description = "Identifiant de la catégorie de véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer une catégorie de véhicule",
            description = "Crée une catégorie de véhicule. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Catégorie de véhicule créée"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Category> create(@RequestBody Category entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier une catégorie de véhicule",
            description = "Remplace les données de la catégorie de véhicule existante. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Catégorie de véhicule mise à jour"),
            @ApiResponse(responseCode = "404", description = "Catégorie de véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public Category update(@Parameter(description = "Identifiant de la catégorie de véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Category entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer une catégorie de véhicule",
            description = "Supprime définitivement une catégorie de véhicule à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Catégorie de véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant de la catégorie de véhicule", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
