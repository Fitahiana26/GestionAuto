package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.dto.DocumentUploadRequest;
import mg.rkmadagascar.gestionautomobile.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import mg.rkmadagascar.gestionautomobile.dto.DocumentSummary;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Documents", description = "Documents rattachés aux ventes : import, consultation, téléchargement (administrateurs)")
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    /** Liste sans contenu (le contenu se télécharge via /{id}/download). */
    @Operation(summary = "Lister les documents",
            description = "Retourne la liste des documents sans leur contenu (à télécharger via /api/documents/{id}/download). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des documents"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<DocumentSummary> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un document",
            description = "Retourne un document à partir de son identifiant. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document retourné"),
            @ApiResponse(responseCode = "404", description = "Document introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public Document getById(@Parameter(description = "Identifiant du document", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        return service.findById(id);
    }

    /**
     * Toujours servi en pièce jointe binaire, quel que soit le type déclaré à l'envoi :
     * un fichier HTML ou SVG déposé ne peut pas s'exécuter dans le navigateur.
     */
    @Operation(summary = "Télécharger un document",
            description = "Télécharge le contenu d'un document en pièce jointe binaire (application/octet-stream), quel que soit le type déclaré à l'envoi. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fichier du document", content = @Content(mediaType = "application/octet-stream", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "404", description = "Document introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@Parameter(description = "Identifiant du document", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        Document document = service.findById(id);
        byte[] content = Base64.getDecoder().decode(document.getDocument());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(safeFileName(document.getName()), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(content);
    }

    @Operation(summary = "Créer un document",
            description = "Crée un document à partir d'un objet JSON (contenu en Base64). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Document> create(@RequestBody Document entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @Operation(summary = "Lister les documents d'une vente",
            description = "Retourne les documents rattachés à une vente, sans leur contenu. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Documents de la vente"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/sales/{saleId}")
    public List<DocumentSummary> getBySale(@Parameter(description = "Identifiant de la vente") @PathVariable String saleId) {
        return service.findBySaleId(saleId);
    }

    @Operation(summary = "Importer un document pour une vente (JSON Base64 ou fichier)",
            description = "Rattache un document à une vente. Deux formats acceptés sur cette même URL : application/json (champs name, contentType et contentBase64, 20 Mo maximum) ou multipart/form-data (champs file et name). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document importé"),
            @ApiResponse(responseCode = "400", description = "Nom ou contenu invalide", content = @Content),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping(value = "/sales/{saleId}", consumes = "application/json")
    public ResponseEntity<Document> importBase64(
            @Parameter(description = "Identifiant de la vente") @PathVariable String saleId,
            @Valid @RequestBody DocumentUploadRequest request) {
        Document document = service.createForSale(
                saleId, request.getName(), request.getContentType(), request.getContentBase64());
        return ResponseEntity.status(HttpStatus.CREATED).body(document);
    }

    @Operation(summary = "Importer un document pour une vente (JSON Base64 ou fichier)",
            description = "Rattache un document à une vente. Deux formats acceptés sur cette même URL : application/json (champs name, contentType et contentBase64, 20 Mo maximum) ou multipart/form-data (champs file et name). Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document importé"),
            @ApiResponse(responseCode = "400", description = "Fichier vide ou invalide", content = @Content),
            @ApiResponse(responseCode = "404", description = "Vente introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping(value = "/sales/{saleId}", consumes = "multipart/form-data")
    public ResponseEntity<Document> importFile(
            @Parameter(description = "Identifiant de la vente") @PathVariable String saleId,
            @Parameter(description = "Fichier à importer") @RequestPart("file") MultipartFile file,
            @Parameter(description = "Nom du document", example = "contrat-vente.pdf") @RequestParam String name) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        String contentBase64 = Base64.getEncoder().encodeToString(file.getBytes());
        Document document = service.createForSale(saleId, name, file.getContentType(), contentBase64);
        return ResponseEntity.status(HttpStatus.CREATED).body(document);
    }

    @Operation(summary = "Modifier un document",
            description = "Remplace les données d'un document. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document mis à jour"),
            @ApiResponse(responseCode = "404", description = "Document introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public Document update(@Parameter(description = "Identifiant du document", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Document entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer un document",
            description = "Supprime définitivement un document. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Document supprimé"),
            @ApiResponse(responseCode = "404", description = "Document introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du document", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Télécharger les documents d'une vente (ZIP)",
            description = "Télécharge tous les documents d'une vente dans une archive ZIP. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archive ZIP des documents", content = @Content(mediaType = "application/octet-stream", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "404", description = "Aucun document pour cette vente", content = @Content),
            @ApiResponse(responseCode = "500", description = "Erreur lors de la création de l'archive", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/sale/{saleId}/download")
    public ResponseEntity<byte[]> telechargerDocuments(@Parameter(description = "Identifiant de la vente") @PathVariable String saleId) {
        List<Document> documents = service.findWithContentBySaleId(saleId);
        if (documents.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun document trouvé pour cette vente");
        }

        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(output)) {
                Set<String> usedNames = new HashSet<>();
                for (Document doc : documents) {
                    byte[] contenu = Base64.getDecoder().decode(doc.getDocument());
                    zip.putNextEntry(new ZipEntry(uniqueName(safeFileName(doc.getName()), usedNames)));
                    zip.write(contenu);
                    zip.closeEntry();
                }
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"documents_vente.zip\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(output.toByteArray());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur lors de la création du fichier ZIP");
        }
    }

    /** Retire les caractères de chemin : pas de "../" ni de dossier dans un nom de fichier. */
    private static String safeFileName(String name) {
        String cleaned = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return cleaned.isEmpty() || cleaned.matches("\\.+") ? "document" : cleaned;
    }

    /** Deux documents du même nom dans une vente ne doivent pas faire échouer le ZIP. */
    private static String uniqueName(String name, Set<String> usedNames) {
        String candidate = name;
        int counter = 2;
        while (!usedNames.add(candidate.toLowerCase())) {
            int dot = name.lastIndexOf('.');
            candidate = dot > 0
                    ? name.substring(0, dot) + " (" + counter + ")" + name.substring(dot)
                    : name + " (" + counter + ")";
            counter++;
        }
        return candidate;
    }
}
