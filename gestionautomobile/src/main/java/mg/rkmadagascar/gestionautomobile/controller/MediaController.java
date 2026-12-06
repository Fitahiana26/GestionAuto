package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.Media;
import mg.rkmadagascar.gestionautomobile.dto.VideoMediaRequest;
import mg.rkmadagascar.gestionautomobile.service.MediaService;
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
import jakarta.validation.Valid;

import java.util.List;

@Tag(name = "Médias", description = "Gestion des médias (images et fichiers référencés par URL)")
@RestController
@RequestMapping("/api/medias")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService service;

    @Operation(summary = "Lister les médias",
            description = "Retourne la liste complète des médias. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée")
    })
    @SecurityRequirements
    @GetMapping
    public List<Media> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un média",
            description = "Retourne un média à partir de son identifiant. Accès public (sans authentification).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Média retourné"),
            @ApiResponse(responseCode = "404", description = "Média introuvable", content = @Content)
    })
    @SecurityRequirements
    @GetMapping("/{id}")
    public Media getById(@Parameter(description = "Identifiant du média", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un média",
            description = "Crée un média. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Média créé"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Media> create(@RequestBody Media entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Ajouter une vidéo Facebook",
            description = "Enregistre une URL Facebook validée, encodée en Base64 dans la colonne url. La date est fixée automatiquement au jour courant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Vidéo créée"),
            @ApiResponse(responseCode = "400", description = "URL Facebook ou description invalide", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping("/videos")
    public ResponseEntity<Media> createVideo(@Valid @RequestBody VideoMediaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createVideo(request));
    }

    @Operation(summary = "Modifier un média",
            description = "Remplace les données du média existant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Média mis à jour"),
            @ApiResponse(responseCode = "404", description = "Média introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public Media update(@Parameter(description = "Identifiant du média", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Media entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un média",
            description = "Supprime définitivement un média à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Média introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du média", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
