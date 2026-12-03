package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.PaymentStatus;
import mg.rkmadagascar.gestionautomobile.service.PaymentStatusService;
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

@Tag(name = "Statuts de paiement", description = "Gestion des statuts de paiement")
@RestController
@RequestMapping("/api/payment-status")
@RequiredArgsConstructor
public class PaymentStatusController {

    private final PaymentStatusService service;

    @Operation(summary = "Lister les statuts de paiement",
            description = "Retourne la liste complète des statuts de paiement. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @GetMapping
    public List<PaymentStatus> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un statut de paiement",
            description = "Retourne un statut de paiement à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut de paiement retourné"),
            @ApiResponse(responseCode = "404", description = "Statut de paiement introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @GetMapping("/{id}")
    public PaymentStatus getById(@Parameter(description = "Identifiant du statut de paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un statut de paiement",
            description = "Crée un statut de paiement. L'identifiant éventuellement fourni est ignoré et généré par le serveur. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Statut de paiement créé"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping
    public ResponseEntity<PaymentStatus> create(@RequestBody PaymentStatus entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Modifier un statut de paiement",
            description = "Remplace les données du statut de paiement existant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut de paiement mis à jour"),
            @ApiResponse(responseCode = "404", description = "Statut de paiement introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PutMapping("/{id}")
    public PaymentStatus update(@Parameter(description = "Identifiant du statut de paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody PaymentStatus entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un statut de paiement",
            description = "Supprime définitivement un statut de paiement à partir de son identifiant. Réservé aux administrateurs (rôle ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Suppression effectuée"),
            @ApiResponse(responseCode = "404", description = "Statut de paiement introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du statut de paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
