package mg.rkmadagascar.gestionautomobile.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.dto.InvoiceResponse;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Entreprise;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.EntrepriseRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvoiceService {

    private static final String INVOICE_PREFIX = "facture-";
    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final DocumentRepository documentRepository;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SaleRepository saleRepository;
    private final PaymentRepository paymentRepository;
    private final EntrepriseRepository entrepriseRepository;

    public InvoiceService(
            DocumentRepository documentRepository,
            SaleRepository saleRepository,
            PaymentRepository paymentRepository,
            EntrepriseRepository entrepriseRepository) {
        this.documentRepository = documentRepository;
        this.saleRepository = saleRepository;
        this.paymentRepository = paymentRepository;
        this.entrepriseRepository = entrepriseRepository;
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
        Entreprise entreprise = entrepriseRepository.findById(EntrepriseService.ENTREPRISE_ID)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Configurez d'abord les informations de l'entreprise"));
        String fileName = invoiceFileName(saleId);
        List<Payment> payments = paymentRepository.findBySaleIdOrderByDatePaymentAsc(saleId);

        // La facture est régénérée à chaque demande pour refléter les derniers paiements.
        Document invoice = documentRepository.findBySaleIdAndNameAndContentType(
                saleId, fileName, PDF_CONTENT_TYPE).orElseGet(Document::new);
        invoice.setSale(sale);
        invoice.setUser(sale.getUser());
        invoice.setName(fileName);
        invoice.setContentType(PDF_CONTENT_TYPE);
        invoice.setDateDoc(LocalDate.now());
        invoice.setDocument(Base64.getEncoder().encodeToString(generatePdf(entreprise, sale, payments)));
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

    private byte[] generatePdf(Entreprise entreprise, Sale sale, List<Payment> payments) {
        try (SalePdfWriter pdf = new SalePdfWriter()) {
            pdf.title("FACTURE", "N° " + invoiceNumber(sale) + "  -  Date : " + date(LocalDate.now()));

            pdf.section("Vendeur");
            pdf.row("Entreprise", printable(entreprise.getName()));
            pdf.row("Adresse", printable(entreprise.getAddress()));
            pdf.row("NIF", printable(entreprise.getNif()));
            pdf.row("STAT", printable(entreprise.getStat()));

            pdf.section("Acheteur");
            User buyer = sale.getUser();
            pdf.row("Nom", clientName(buyer));
            pdf.row("CIN", printable(buyer == null ? null : buyer.getCin()));
            pdf.row("Adresse", printable(buyer == null ? null : buyer.getAddress()));
            pdf.row("Téléphone", printable(buyer == null ? null : buyer.getContact()));
            pdf.row("Email", printable(buyer == null ? null : buyer.getEmail()));

            pdf.section("Voiture");
            Car car = sale.getCar();
            pdf.row("Marque", printable(car == null || car.getBrand() == null ? null : car.getBrand().getLibelle()));
            pdf.row("Nom", printable(car == null ? null : car.getNameCar()));
            pdf.row("Modèle", printable(car == null ? null : car.getModel()));
            pdf.row("Année", printable(car == null ? null : car.getYears()));
            pdf.row("Couleur", printable(car == null ? null : car.getColor()));
            pdf.row("Immatriculation", printable(car == null ? null : car.getRegistrationNumber()));
            pdf.row("N° de châssis", printable(car == null ? null : car.getChassisNumber()));
            pdf.row("Kilométrage", car == null || car.getMileage() == null ? "Non renseigné" : car.getMileage().stripTrailingZeros().toPlainString() + " km");

            pdf.section("Vente");
            pdf.row("N° de vente", printable(sale.getId()));
            pdf.row("Date de vente", printable(date(sale.getDateOfSale())));
            pdf.row("Prix de vente", SalePdfWriter.amount(sale.getSellingPrice()));
            pdf.row("Échéance", printable(date(sale.getDueDate())));

            pdf.section("Paiements");
            BigDecimal paid = BigDecimal.ZERO;
            if (payments.isEmpty()) {
                pdf.paragraph("Aucun paiement enregistré.");
            }
            for (Payment payment : payments) {
                if (payment.getMontant() != null) {
                    paid = paid.add(payment.getMontant());
                }
                pdf.heading(SalePdfWriter.amount(payment.getMontant()) + "  -  " + printable(date(payment.getDatePayment())));
                pdf.row("Type de paiement", printable(payment.getPaymentCategory() == null
                        ? null : payment.getPaymentCategory().getPaymentCategory()));
                pdf.row("Référence", printable(payment.getReferencePayment()));
            }
            pdf.space(8);
            pdf.total("Total payé", SalePdfWriter.amount(paid));
            BigDecimal remaining = sale.getSellingPrice() == null ? null : sale.getSellingPrice().subtract(paid);
            pdf.total("Reste à payer", SalePdfWriter.amount(remaining));
            return pdf.finish();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Impossible de générer le PDF de la facture", exception);
        }
    }

    private String invoiceNumber(Sale sale) {
        return "F-" + sale.getId();
    }

    private String clientName(User user) {
        if (user == null) {
            return "Non renseigné";
        }
        String name = join(user.getFirstName(), user.getName());
        return name == null ? "Non renseigné" : name;
    }

    private String join(String first, String second) {
        String joined = ((first == null ? "" : first.trim() + " ") + (second == null ? "" : second.trim())).trim();
        return joined.isEmpty() ? null : joined;
    }

    private String date(LocalDate value) {
        return value == null ? null : DATE_FORMAT.format(value);
    }

    private String date(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMAT.format(value);
    }

    private String printable(Object value) {
        return value == null ? "Non renseigné" : value.toString();
    }
}
