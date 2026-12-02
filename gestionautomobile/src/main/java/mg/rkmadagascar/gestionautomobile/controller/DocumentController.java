package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.dto.DocumentUploadRequest;
import mg.rkmadagascar.gestionautomobile.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;



import java.util.List;
import java.util.Base64;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    @GetMapping
    public List<Document> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Document getById(@PathVariable String id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Document> create(@RequestBody Document entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
    }

    @GetMapping("/sales/{saleId}")
    public List<Document> getBySale(@PathVariable String saleId) {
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

    List<Document> documents = service.findBySaleId(saleId);

    if (documents.isEmpty()) {
        throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Aucun document trouvé pour cette vente"
        );
    }

    try {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (ZipOutputStream zip = new ZipOutputStream(output)) {

            for (Document doc : documents) {

                byte[] contenu = Base64.getDecoder()
                        .decode(doc.getDocument());

                String nomFichier = doc.getName()
                        .replaceAll("[\\\\/:*?\"<>|]", "_");

                zip.putNextEntry(new ZipEntry(nomFichier));
                zip.write(contenu);
                zip.closeEntry();
            }
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"documents_vente.zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(output.toByteArray());

    } catch (IOException e) {
        throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erreur lors de la création du fichier ZIP"
        );
    }
}
}
