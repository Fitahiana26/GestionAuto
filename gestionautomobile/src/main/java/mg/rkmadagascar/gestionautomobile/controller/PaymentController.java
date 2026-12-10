package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import mg.rkmadagascar.gestionautomobile.dto.PaymentDetailDTO;
import mg.rkmadagascar.gestionautomobile.dto.PaymentListItemDTO;
import mg.rkmadagascar.gestionautomobile.dto.PaymentRequest;
import mg.rkmadagascar.gestionautomobile.dto.ReservationDepositRequest;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Paiements", description = "Enregistrement et suivi des paiements des ventes (administrateurs)")
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;

    @Operation(summary = "Lister les paiements",
            description = "Retourne tous les paiements. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des paiements"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<Payment> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un paiement",
            description = "Retourne un paiement à partir de son identifiant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paiement retourné"),
            @ApiResponse(responseCode = "404", description = "Paiement introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public Payment getById(@Parameter(description = "Identifiant du paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }


    @Operation(summary = "Modifier un paiement",
            description = "Remplace les données d'un paiement. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paiement mis à jour"),
            @ApiResponse(responseCode = "404", description = "Paiement introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public Payment update(@Parameter(description = "Identifiant du paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Payment entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un paiement",
            description = "Supprime définitivement un paiement. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Paiement supprimé"),
            @ApiResponse(responseCode = "404", description = "Paiement introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Enregistrer un paiement",
            description = "Enregistre un paiement sur une vente et met à jour le montant restant dû. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paiement enregistré"),
            @ApiResponse(responseCode = "400", description = "Données de paiement invalides", content = @Content),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
     @PostMapping
    public ResponseEntity<Payment> enregistrerPaiement(
            @RequestBody PaymentRequest request) {

        Payment payment =
                service.enregistrerPaiement(request);

        return ResponseEntity.ok(payment);
    }

    @Operation(summary = "Enregistrer l'acompte d'une réservation",
            description = "Crée la vente et enregistre l'acompte en une seule opération, puis confirme la réservation. "
                    + "Si le paiement est refusé, la vente n'est pas enregistrée. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vente créée, acompte enregistré, réservation confirmée"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "409", description = "Réservation expirée ou voiture déjà réservée/vendue", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping("/acompte")
    public ResponseEntity<Payment> enregistrerAcompte(@RequestBody ReservationDepositRequest request) {
        return ResponseEntity.ok(service.enregistrerAcompteAvecVente(request));
    }

    @Operation(summary = "Lister les paiements (vue détaillée)",
            description = "Retourne la liste des paiements enregistrés. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des paiements"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("lister")
    public ResponseEntity<List<PaymentListItemDTO>> listerPaiements() {
        return ResponseEntity.ok(service.listerPaiements());
    }

    @Operation(summary = "Détail des paiements d'une vente",
            description = "Retourne le client, le véhicule, le montant payé, le reste à payer et la liste des paiements d'une vente. Réservé aux administrateurs.")
    //@ApiResponses({
      //      @ApiResponse(responseCode = "200", description = "Détail des paiements de la vente"),
//    @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
  //          @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
    //        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    // })
    @GetMapping("/vente/{saleId}")
    public ResponseEntity<PaymentDetailDTO> getDetailPaiementVente(
    @Parameter(description = "Identifiant de la vente") @PathVariable String saleId) {

            return ResponseEntity.ok(
            service.getDetailPaiementVente(saleId)
    );
    }
}
