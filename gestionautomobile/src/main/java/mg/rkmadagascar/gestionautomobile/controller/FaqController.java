package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.Faq;
import mg.rkmadagascar.gestionautomobile.service.FaqService;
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

@Tag(name = "FAQ", description = "Gestion des questions fréquentes")
@RestController
@RequestMapping("/api/faqs")
@RequiredArgsConstructor
public class FaqController {

    private final FaqService service;

    @Operation(summary = "Lister les questions fréquentes",
            description = "Retourne la liste complète des questions fréquentes. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée")
    })
    @SecurityRequirements
    @GetMapping
    public List<Faq> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter une question fréquente",
            description = "Retourne une question fréquente à partir de son identifiant. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Question fréquente retournée"),
            @ApiResponse(responseCode = "404", description = "Question fréquente introuvable", content = @Content)
    })
    @SecurityRequirements
    @GetMapping("/{id}")
    public Faq getById(@Parameter(description = "Identifiant de la question fréquente", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer une question fréquente",
            description = "Crée une question fréquente. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Question fréquente créée"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Faq> create(@RequestBody Faq entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier une question fréquente",
            description = "Remplace les données de la question fréquente existante. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Question fréquente mise à jour"),
            @ApiResponse(responseCode = "404", description = "Question fréquente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public Faq update(@Parameter(description = "Identifiant de la question fréquente", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Faq entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer une question fréquente",
            description = "Supprime définitivement une question fréquente à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Question fréquente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
                    @Parameter(description = "Identifiant de la question fréquente", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
            service.delete(id);
            return ResponseEntity.noContent().build();
    }

    
}