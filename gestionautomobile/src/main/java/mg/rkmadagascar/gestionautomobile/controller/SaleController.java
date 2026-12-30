package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mg.rkmadagascar.gestionautomobile.dto.CancelSaleRequest;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.service.SaleService;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Ventes", description = "Gestion des ventes de véhicules (administrateurs)")
@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService service;

    

    @Operation(summary = "Lister les ventes",
            description = "Retourne toutes les ventes. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des ventes"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public ResponseEntity<List<Sale>> getAll() {
    return ResponseEntity.ok(service.findAll());
    }

    @Operation(summary = "Consulter une vente",
            description = "Retourne une vente à partir de son identifiant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vente retournée"),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<Sale> getById(@Parameter(description = "Identifiant de la vente", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        Sale sale = service.findById(id);
        if (sale == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(sale);
    }


    @Operation(summary = "Modifier une vente",
            description = "Remplace les données d'une vente. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vente mise à jour"),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public Sale update(@Parameter(description = "Identifiant de la vente", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Sale entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Annuler une vente après un acompte",
            description = "Le client renonce après la date limite de paiement : l'acompte reste acquis et la voiture est remise en vente.")
    @PutMapping("/{id}/annuler")
    public Sale annuler(@PathVariable String id, @Valid @RequestBody CancelSaleRequest request,
            Authentication authentication) {
        return service.annulerApresAcompte(id, request.reason(), authentication.getName());
    }

    @Operation(summary = "Supprimer une vente",
            description = "Supprime définitivement une vente. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Vente supprimée"),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant de la vente", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
    @Operation(summary = "Enregistrer une vente",
            description = "Crée une vente pour le véhicule et le client indiqués, au prix défini sur la voiture et avec une date d'échéance. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Vente créée"),
            @ApiResponse(responseCode = "400", description = "Paramètres manquants ou invalides", content = @Content),
            @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    @PreAuthorize("hasAuthority('VENTES_CREER')")
    public ResponseEntity<Sale> creerVente(
        @Parameter(description = "Identifiant du véhicule vendu") @RequestParam String carId,
        @Parameter(description = "Identifiant du client acheteur") @RequestParam String clientId,
        @RequestParam
        @Parameter(description = "Date d'échéance du paiement (AAAA-MM-JJ)", example = "2025-06-30") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dueDate,
        @RequestParam(required = false)
        @Parameter(description = "Prix de vente modifiable, par défaut le prix de la voiture", example = "25000000")
        BigDecimal sellingPrice) {

    Sale sale = service.creerVente(carId, clientId, dueDate, sellingPrice);

    return ResponseEntity.status(HttpStatus.CREATED).body(sale);
    }

    @Operation(summary = "Lister les ventes en retard de paiement",
            description = "Retourne les ventes dont l'échéance est dépassée avec un solde restant dû. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ventes en retard de paiement"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/paiements-en-retard")
    public ResponseEntity<List<Sale>> findPaiementsEnRetard() {
        return ResponseEntity.ok(service.findPaiementsEnRetard());
    }

}
