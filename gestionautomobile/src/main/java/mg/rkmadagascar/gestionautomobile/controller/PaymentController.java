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
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "Paiements", description = "Enregistrement et suivi des paiements des ventes (administrateurs)")
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

        private final PaymentService service;

        @Operation(summary = "Lister les paiements", description = "Retourne tous les paiements. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Liste des paiements"),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping
        public List<Payment> getAll() {
                return service.findAll();
        }

        @Operation(summary = "Consulter un paiement", description = "Retourne un paiement à partir de son identifiant. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Paiement retourné"),
                        @ApiResponse(responseCode = "404", description = "Paiement introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping("/{id}")
        public Payment getById(
                        @Parameter(description = "Identifiant du paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
                return service.findById(id);
        }

        @Operation(summary = "Justificatif d'un paiement", description = "Affiche les images et PDF ; un document Word est téléchargé.")
        @GetMapping("/{id}/justificatif")
        public ResponseEntity<Resource> getJustificatif(@PathVariable String id) {
                Resource file = new FileSystemResource(service.findJustificatif(id));
                MediaType type = MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM);
                boolean displayable = type.getType().equals("image") || type.equals(MediaType.APPLICATION_PDF);
                return ResponseEntity.ok()
                                .contentType(type)
                                .header(HttpHeaders.CONTENT_DISPOSITION,
                                                (displayable ? "inline" : "attachment") + "; filename=\"" + file.getFilename() + "\"")
                                .body(file);
        }

        @Operation(summary = "Modifier un paiement", description = "Remplace les données d'un paiement. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Paiement mis à jour"),
                        @ApiResponse(responseCode = "404", description = "Paiement introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @PutMapping("/{id}")
        public Payment update(
                        @Parameter(description = "Identifiant du paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id,
                        @RequestBody Payment entity) {
                return service.update(id, entity);
        }

        @Operation(summary = "Supprimer un paiement", description = "Supprime définitivement un paiement. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "Paiement supprimé"),
                        @ApiResponse(responseCode = "404", description = "Paiement introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> delete(
                        @Parameter(description = "Identifiant du paiement", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
                service.delete(id);
                return ResponseEntity.noContent().build();
        }

        @Operation(summary = "Enregistrer un paiement", description = "Enregistre un paiement sur une vente et met à jour le montant restant dû. Le justificatif est facultatif. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Paiement enregistré"),
                        @ApiResponse(responseCode = "400", description = "Données de paiement invalides", content = @Content),
                        @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        public ResponseEntity<Payment> enregistrerPaiement(
                        @RequestPart("data") PaymentRequest request,
                        @RequestPart(value = "justificatif", required = false) MultipartFile justificatif) {

                return ResponseEntity.ok(service.enregistrerPaiement(request, justificatif));
        }

        // Enregistrement sans justificatif (application/json)
        @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<Payment> enregistrerPaiementJson(
                        @RequestBody PaymentRequest request) {

                return ResponseEntity.ok(service.enregistrerPaiement(request, null));
        }
        @PostMapping(value = "/acompte", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        public ResponseEntity<Payment> enregistrerAcompte(
                        @RequestPart("data") ReservationDepositRequest request,
                        @RequestPart(value = "justificatif", required = false) MultipartFile justificatif) {

                return ResponseEntity.ok(service.enregistrerAcompteAvecVente(request, justificatif));
        }

        @Operation(summary = "Lister les paiements (vue détaillée)", description = "Retourne la liste des paiements enregistrés. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Liste des paiements"),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping("lister")
        public ResponseEntity<List<PaymentListItemDTO>> listerPaiements() {
                return ResponseEntity.ok(service.listerPaiements());
        }

        @Operation(summary = "Détail des paiements d'une vente", description = "Retourne le client, le véhicule, le montant payé, le reste à payer et la liste des paiements d'une vente. Réservé aux administrateurs.")
        @GetMapping("/vente/{saleId}")
        public ResponseEntity<PaymentDetailDTO> getDetailPaiementVente(
                        @Parameter(description = "Identifiant de la vente") @PathVariable String saleId) {

                return ResponseEntity.ok(service.getDetailPaiementVente(saleId));
        }
}