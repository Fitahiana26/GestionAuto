package mg.rkmadagascar.gestionautomobile.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import mg.rkmadagascar.gestionautomobile.dto.DocumentSummary;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.Entreprise;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.EntrepriseRepository;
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
public class ContractService {

    private static final String CONTRACT_PREFIX = "contrat-vente-";
    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter PAYMENT_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DocumentRepository documentRepository;
    private final SaleRepository saleRepository;
    private final PaymentRepository paymentRepository;
    private final EntrepriseRepository entrepriseRepository;

    public ContractService(
            DocumentRepository documentRepository,
            SaleRepository saleRepository,
            PaymentRepository paymentRepository,
            EntrepriseRepository entrepriseRepository) {
        this.documentRepository = documentRepository;
        this.saleRepository = saleRepository;
        this.paymentRepository = paymentRepository;
        this.entrepriseRepository = entrepriseRepository;
    }

    @Transactional
    public DocumentSummary generateForSale(String saleId) {
        Entreprise entreprise = entrepriseRepository.findById(EntrepriseService.ENTREPRISE_ID)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Configurez d'abord les informations de l'entreprise"));
        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Vente introuvable : " + saleId));
        List<Payment> payments = paymentRepository.findBySaleIdOrderByDatePaymentAsc(saleId);
        String fileName = contractFileName(saleId);

        Document document = documentRepository.findBySaleIdAndNameAndContentType(
                saleId, fileName, PDF_CONTENT_TYPE).orElseGet(Document::new);
        document.setSale(sale);
        document.setName(fileName);
        document.setContentType(PDF_CONTENT_TYPE);
        document.setDateDoc(LocalDate.now());
        document.setDocument(Base64.getEncoder().encodeToString(generatePdf(entreprise, sale, payments)));

        return toSummary(documentRepository.save(document));
    }

    private byte[] generatePdf(Entreprise entreprise, Sale sale, List<Payment> payments) {
        List<String> lines = contractLines(entreprise, sale, payments);
        try (PDDocument pdf = new PDDocument();
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            int lineIndex = 0;
            boolean firstPage = true;
            while (lineIndex < lines.size()) {
                PDPage page = new PDPage(PDRectangle.A4);
                pdf.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
                    float y = 780;
                    if (firstPage) {
                        writeLine(content, "CONTRAT DE VENTE DE VEHICULE", y,
                                new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 16);
                        y -= 36;
                        firstPage = false;
                    }

                    while (lineIndex < lines.size() && y > 45) {
                        String line = lines.get(lineIndex++);
                        if (line.isEmpty()) {
                            y -= 10;
                            continue;
                        }
                        boolean heading = line.startsWith("##");
                        writeLine(
                                content,
                                heading ? line.substring(2) : line,
                                y,
                                new PDType1Font(heading
                                        ? Standard14Fonts.FontName.HELVETICA_BOLD
                                        : Standard14Fonts.FontName.HELVETICA),
                                heading ? 12 : 10);
                        y -= heading ? 22 : 17;
                    }
                }
            }
            pdf.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Impossible de générer le contrat PDF", exception);
        }
    }

    private List<String> contractLines(Entreprise entreprise, Sale sale, List<Payment> payments) {
        List<String> lines = new ArrayList<>();
        lines.add("##VENDEUR");
        lines.add("Entreprise : " + printable(entreprise.getName()));
        lines.add("Adresse : " + printable(entreprise.getAddress()));
        lines.add("NIF : " + printable(entreprise.getNif()) + " | STAT : " + printable(entreprise.getStat()));
        lines.add("");

        lines.add("##ACHETEUR");
        User buyer = sale.getUser();
        lines.add("Nom : " + printable(clientName(sale)));
        lines.add("CIN : " + printable(buyer == null ? null : buyer.getCin()));
        lines.add("Adresse : " + printable(buyer == null ? null : buyer.getAddress()));
        lines.add("Telephone : " + printable(buyer == null ? null : buyer.getContact()));
        lines.add("Email : " + printable(buyer == null ? null : buyer.getEmail()));
        lines.add("");

        lines.add("##VEHICULE");
        Car car = sale.getCar();
        lines.add("Marque : " + printable(car == null || car.getBrand() == null
                ? null
                : car.getBrand().getLibelle()));
        lines.add("Modele : " + printable(car == null ? null : car.getModel()));
        lines.add("Annee : " + printable(car == null ? null : car.getYears()));
        lines.add("Immatriculation : " + printable(car == null ? null : car.getRegistrationNumber()));
        lines.add("Numero de chassis : " + printable(car == null ? null : car.getChassisNumber()));
        lines.add("Kilometrage : " + printable(car == null ? null : car.getMileage()) + " km");
        lines.add("Energie : " + printable(car == null || car.getFuelType() == null
                ? null
                : car.getFuelType().getLibelle()));
        lines.add("Puissance : " + printable(car == null ? null : car.getPuissance()));
        lines.add("");

        lines.add("##VENTE");
        lines.add("Numero de vente : " + printable(sale.getId()));
        lines.add("Date de vente : " + printable(sale.getDateOfSale() == null
                ? null
                : DATE_FORMAT.format(sale.getDateOfSale())));
        lines.add("Prix de vente : " + printable(sale.getSellingPrice()) + " Ar");
        lines.add("");

        lines.add("##PAIEMENTS ENREGISTRES");
        if (payments.isEmpty()) {
            lines.add("Aucun paiement enregistre.");
        } else {
            for (Payment payment : payments) {
                lines.add("Type : " + printable(payment.getPaymentCategory() == null
                        ? null
                        : payment.getPaymentCategory().getPaymentCategory())
                        + " | Montant : " + printable(payment.getMontant()) + " Ar"
                        + " | Date : " + printable(payment.getDatePayment() == null
                                ? null
                                : PAYMENT_DATE_FORMAT.format(payment.getDatePayment()))
                        + " | Reference : " + printable(payment.getReferencePayment()));
            }
        }
        lines.add("");
        lines.add("Recapitulatif de la vente et des paiements enregistres.");
        lines.add("");
        lines.add("Date et lieu : ______________________________________________");
        lines.add("");
        lines.add("Signature du vendeur : ____________________");
        lines.add("Signature de l'acheteur : __________________");
        return wrapLines(lines, 100);
    }

    private List<String> wrapLines(List<String> lines, int maxLength) {
        List<String> wrapped = new ArrayList<>();
        for (String line : lines) {
            if (line.isEmpty() || line.length() <= maxLength) {
                wrapped.add(line);
                continue;
            }
            StringBuilder current = new StringBuilder();
            for (String word : line.split(" ")) {
                if (current.length() > 0 && current.length() + word.length() + 1 > maxLength) {
                    wrapped.add(current.toString());
                    current.setLength(0);
                }
                if (current.length() > 0) {
                    current.append(' ');
                }
                current.append(word);
            }
            if (current.length() > 0) {
                wrapped.add(current.toString());
            }
        }
        return wrapped;
    }

    private void writeLine(PDPageContentStream content, String text, float y, PDType1Font font, float fontSize)
            throws IOException {
        content.beginText();
        content.setFont(font, fontSize);
        content.newLineAtOffset(50, y);
        content.showText(toPdfText(text));
        content.endText();
    }

    private String clientName(Sale sale) {
        if (sale.getUser() == null) {
            return "Non renseigne";
        }
        String firstName = sale.getUser().getFirstName();
        String name = sale.getUser().getName();
        return ((firstName == null ? "" : firstName + " ") + (name == null ? "" : name)).trim();
    }

    private String printable(Object value) {
        return value == null ? "Non renseigne" : value.toString();
    }

    private String contractFileName(String saleId) {
        String safeSaleId = saleId.replaceAll("[^A-Za-z0-9._-]", "_");
        return CONTRACT_PREFIX + safeSaleId + ".pdf";
    }

    private DocumentSummary toSummary(Document document) {
        return new DocumentSummary(
                document.getId(),
                document.getName(),
                document.getContentType(),
                document.getDateDoc(),
                document.getSale().getId());
    }

    private String toPdfText(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\x20-\\x7E]", "?");
    }
}
