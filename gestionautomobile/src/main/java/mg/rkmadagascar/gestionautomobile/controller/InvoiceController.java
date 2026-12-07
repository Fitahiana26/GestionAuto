package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.InvoiceResponse;
import mg.rkmadagascar.gestionautomobile.service.InvoiceService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Factures", description = "Génération, consultation et téléchargement des factures de vente (administrateurs)")
@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @Operation(summary = "Lister les factures",
            description = "Retourne toutes les factures générées. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des factures"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<InvoiceResponse> findAll() {
        return invoiceService.findAll();
    }

    @Operation(summary = "Consulter une facture",
            description = "Retourne les métadonnées d'une facture. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facture retournée"),
            @ApiResponse(responseCode = "404", description = "Facture introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public InvoiceResponse findById(@Parameter(description = "Identifiant de la facture", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return invoiceService.findById(id);
    }

    @Operation(summary = "Facture d'une vente",
            description = "Retourne la facture associée à une vente. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facture retournée"),
            @ApiResponse(responseCode = "404", description = "Aucune facture pour cette vente", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/sale/{saleId}")
    public InvoiceResponse findBySaleId(@Parameter(description = "Identifiant de la vente") @PathVariable String saleId) {
        return invoiceService.findBySaleId(saleId);
    }

    @Operation(summary = "Générer la facture d'une vente",
            description = "Génère (ou régénère) la facture PDF d'une vente. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Facture générée"),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping("/generate/{saleId}")
    public ResponseEntity<InvoiceResponse> generate(@Parameter(description = "Identifiant de la vente") @PathVariable String saleId) {
        return ResponseEntity.ok(invoiceService.generateForSale(saleId));
    }

    @Operation(summary = "Télécharger une facture (PDF)",
            description = "Télécharge le fichier PDF d'une facture (en-tête Content-Disposition: attachment). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fichier PDF de la facture", content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "404", description = "Facture introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@Parameter(description = "Identifiant de la facture", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        byte[] pdf = invoiceService.download(id);
        String fileName = invoiceService.findById(id).name();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString())
                .body(pdf);
    }
}
