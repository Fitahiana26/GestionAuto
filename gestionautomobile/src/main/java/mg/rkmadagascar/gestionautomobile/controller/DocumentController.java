package mg.rkmadagascar.gestionautomobile.controller;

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
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DocumentSummary;
import mg.rkmadagascar.gestionautomobile.dto.DocumentUploadRequest;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.service.DocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    /** Liste sans contenu (le contenu se télécharge via /{id}/download). */
    @GetMapping
    public List<DocumentSummary> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Document getById(@PathVariable String id) {
        return service.findById(id);
    }

    /**
     * Toujours servi en pièce jointe binaire, quel que soit le type déclaré à l'envoi :
     * un fichier HTML ou SVG déposé ne peut pas s'exécuter dans le navigateur.
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable String id) {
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

    @PostMapping
    public ResponseEntity<Document> create(@RequestBody Document entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @GetMapping("/sales/{saleId}")
    public List<DocumentSummary> getBySale(@PathVariable String saleId) {
        return service.findBySaleId(saleId);
    }

    @PostMapping(value = "/sales/{saleId}", consumes = "application/json")
    public ResponseEntity<Document> importBase64(
            @PathVariable String saleId,
            @Valid @RequestBody DocumentUploadRequest request) {
        Document document = service.createForSale(
                saleId, request.getName(), request.getContentType(), request.getContentBase64());
        return ResponseEntity.status(HttpStatus.CREATED).body(document);
    }

    @PostMapping(value = "/sales/{saleId}", consumes = "multipart/form-data")
    public ResponseEntity<Document> importFile(
            @PathVariable String saleId,
            @RequestPart("file") MultipartFile file,
            @RequestParam String name) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        String contentBase64 = Base64.getEncoder().encodeToString(file.getBytes());
        Document document = service.createForSale(saleId, name, file.getContentType(), contentBase64);
        return ResponseEntity.status(HttpStatus.CREATED).body(document);
    }

    @PutMapping("/{id}")
    public Document update(@PathVariable String id, @RequestBody Document entity) {
        return service.update(id, entity);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/sale/{saleId}/download")
    public ResponseEntity<byte[]> telechargerDocuments(@PathVariable String saleId) {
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
