package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.dto.DocumentSummary;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository repository;
    private final SaleRepository saleRepository;

    private static final int MAX_DOCUMENT_BYTES = 15 * 1024 * 1024;
    private static final int MAX_BASE64_LENGTH = 20_971_520;

    @Transactional(readOnly = true)
    public List<DocumentSummary> findAll() {
        return repository.findAllSummaries();
    }

    @Transactional(readOnly = true)
    public Document findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable : " + id));
    }

    @Transactional
    public Document create(Document entity) {
        if (entity.getSale() == null || entity.getSale().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La vente liée au document est obligatoire");
        }
        return createForSale(entity.getSale().getId(), entity.getName(), entity.getContentType(), entity.getDocument());
    }

    @Transactional(readOnly = true)
    public List<DocumentSummary> findBySaleId(String saleId) {
        requireSale(saleId);
        return repository.findSummariesBySaleId(saleId);
    }

    /** Documents d'une vente AVEC leur contenu : réservé au téléchargement ZIP. */
    @Transactional(readOnly = true)
    public List<Document> findWithContentBySaleId(String saleId) {
        requireSale(saleId);
        return repository.findBySaleIdOrderByDateDocDesc(saleId);
    }

    @Transactional
    public Document createForSale(String saleId, String name, String contentType, String contentBase64) {
        Sale sale = requireSale(saleId);
        Document document = new Document();
        document.setSale(sale);
        document.setUser(sale.getUser());
        applyContent(document, name, contentType, contentBase64);
        return repository.save(document);
    }

    /** Mise à jour partielle, avec les mêmes contrôles (taille, Base64...) qu'à la création. */
    @Transactional
    public Document update(String id, Document entity) {
        Document document = findById(id);
        if (entity.getSale() != null && entity.getSale().getId() != null) {
            Sale sale = requireSale(entity.getSale().getId());
            document.setSale(sale);
            document.setUser(sale.getUser());
        }
        applyContent(
                document,
                entity.getName() != null ? entity.getName() : document.getName(),
                entity.getContentType() != null ? entity.getContentType() : document.getContentType(),
                entity.getDocument() != null ? entity.getDocument() : document.getDocument());
        return repository.save(document);
    }

    private void applyContent(Document document, String name, String contentType, String contentBase64) {
        if (name == null || name.isBlank() || name.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom du document doit contenir 1 à 255 caractères");
        }
        if (contentType != null && contentType.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le type de contenu ne peut pas dépasser 100 caractères");
        }
        if (contentBase64 == null || contentBase64.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le contenu Base64 est obligatoire");
        }
        if (contentBase64.length() > MAX_BASE64_LENGTH) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Le document dépasse 15 Mo");
        }

        final byte[] content;
        try {
            content = Base64.getDecoder().decode(contentBase64);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le contenu du document doit être en Base64 valide");
        }
        if (content.length > MAX_DOCUMENT_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Le document dépasse 15 Mo");
        }

        document.setName(name);
        document.setContentType(contentType);
        document.setDocument(Base64.getEncoder().encodeToString(content));
        document.setDateDoc(LocalDate.now());
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    private Sale requireSale(String saleId) {
        return saleRepository.findById(saleId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable : " + saleId));
    }
}
