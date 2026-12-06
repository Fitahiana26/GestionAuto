package mg.rkmadagascar.gestionautomobile.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.dto.InvoiceResponse;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvoiceService {

    private static final String INVOICE_PREFIX = "facture-";
    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final DocumentRepository documentRepository;
    private final SaleRepository saleRepository;

    public InvoiceService(DocumentRepository documentRepository, SaleRepository saleRepository) {
        this.documentRepository = documentRepository;
        this.saleRepository = saleRepository;
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> findAll() {
        return documentRepository
                .findByNameStartingWithAndContentTypeOrderByDateDocDesc(INVOICE_PREFIX, PDF_CONTENT_TYPE)
                .stream()
                .map(InvoiceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse findById(String id) {
        return InvoiceResponse.from(requireInvoice(id));
    }

    @Transactional(readOnly = true)
    public InvoiceResponse findBySaleId(String saleId) {
        Document invoice = findInvoiceForSale(saleId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Facture introuvable pour la vente : " + saleId));
        return InvoiceResponse.from(invoice);
    }

    @Transactional
    public InvoiceResponse generateForSale(String saleId) {
        Sale sale = saleRepository.findById(saleId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable : " + saleId));
        String fileName = invoiceFileName(saleId);

        Optional<Document> existingInvoice = documentRepository.findBySaleIdAndNameAndContentType(
                saleId, fileName, PDF_CONTENT_TYPE);
        if (existingInvoice.isPresent()) {
            return InvoiceResponse.from(existingInvoice.get());
        }

        byte[] pdf = generatePdf(sale);
        Document invoice = new Document();
        invoice.setSale(sale);
        invoice.setName(fileName);
        invoice.setContentType(PDF_CONTENT_TYPE);
        invoice.setDateDoc(LocalDate.now());
        invoice.setDocument(Base64.getEncoder().encodeToString(pdf));
        return InvoiceResponse.from(documentRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public byte[] download(String id) {
        Document invoice = requireInvoice(id);
        try {
            return Base64.getDecoder().decode(invoice.getDocument());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Le contenu de la facture est invalide", exception);
        }
    }

    private Document requireInvoice(String id) {
        Document document = documentRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Facture introuvable : " + id));
        if (!isInvoice(document)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Facture introuvable : " + id);
        }
        return document;
    }

    private Optional<Document> findInvoiceForSale(String saleId) {
        return documentRepository.findBySaleIdAndNameAndContentType(
                saleId, invoiceFileName(saleId), PDF_CONTENT_TYPE);
    }

    private boolean isInvoice(Document document) {
        return document.getName() != null
                && document.getName().startsWith(INVOICE_PREFIX)
                && PDF_CONTENT_TYPE.equals(document.getContentType());
    }

    private String invoiceFileName(String saleId) {
        String safeSaleId = saleId.replaceAll("[^A-Za-z0-9._-]", "_");
        return INVOICE_PREFIX + safeSaleId + ".pdf";
    }

    private byte[] generatePdf(Sale sale) {
        try (PDDocument pdf = new PDDocument();
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            pdf.addPage(page);

            try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.newLineAtOffset(50, 780);

                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),
                        20, "FACTURE", 32);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                        12, "Numero : " + invoiceFileName(sale.getId()), 24);
                writeLine(content, null, 12, "Vente : " + sale.getId(), 24);
                writeLine(content, null, 12, "Date de vente : " + printable(sale.getDateOfSale()), 24);
                writeLine(content, null, 12, "Client : " + clientName(sale), 24);
                writeLine(content, null, 12, "Email : " + printable(sale.getUser().getEmail()), 24);
                writeLine(content, null, 12, "Vehicule : " + vehicleName(sale), 24);
                writeLine(content, null, 12, "Prix de vente : " + printable(sale.getSellingPrice()) + " Ar", 24);
                writeLine(content, null, 12, "Echeance : " + printable(sale.getDueDate()), 24);
                writeLine(content, null, 12,
                        "Montant restant : " + printable(sale.getRemainingAmount()) + " Ar", 24);
                content.endText();
            }

            pdf.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Impossible de générer le PDF de la facture", exception);
        }
    }

    private void writeLine(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            String text,
            float lineSpacing) throws IOException {
        content.setFont(font == null
                ? new PDType1Font(Standard14Fonts.FontName.HELVETICA)
                : font, fontSize);
        content.showText(toPdfText(text));
        content.newLineAtOffset(0, -lineSpacing);
    }

    private String clientName(Sale sale) {
        String firstName = sale.getUser().getFirstName();
        String name = sale.getUser().getName();
        return printable(((firstName == null ? "" : firstName + " ")
                + (name == null ? "" : name)).trim());
    }

    private String vehicleName(Sale sale) {
        String name = sale.getCar().getNameCar();
        if (name == null || name.isBlank()) {
            name = sale.getCar().getModel();
        }
        if (sale.getCar().getYears() != null) {
            name = (name == null ? "" : name + " ") + sale.getCar().getYears();
        }
        return printable(name);
    }

    private String printable(Object value) {
        return value == null ? "Non renseigne" : toPdfText(value.toString());
    }

    private String toPdfText(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized.replaceAll("[^\\x20-\\x7E]", "?");
    }
}
