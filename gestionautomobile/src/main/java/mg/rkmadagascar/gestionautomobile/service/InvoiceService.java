package mg.rkmadagascar.gestionautomobile.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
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
        SaleService.requireActive(sale);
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
            pdf.header(
                    printable(entreprise.getName()),
                    "Vente de véhicules d'occasion - "
                            + printable(entreprise.getAddress())
                            + " - NIF : " + printable(entreprise.getNif())
                            + " - STAT : " + printable(entreprise.getStat()),
                    "FACTURE",
                    invoiceNumber(sale),
                    date(LocalDate.now()),
                    "Contrat : " + printable(sale.getId()),
                    entreprise.getLogo());

            User buyer = sale.getUser();
            pdf.party(
                    "Facturé à",
                    clientName(buyer),
                    List.of(
                            "CIN : " + printable(buyer == null ? null : buyer.getCin()),
                            printable(buyer == null ? null : buyer.getAddress()),
                            "Téléphone : " + printable(buyer == null ? null : buyer.getContact()),
                            "Email : " + printable(buyer == null ? null : buyer.getEmail())));

            pdf.section("Voiture");
            Car car = sale.getCar();
            BigDecimal paid = BigDecimal.ZERO;
            for (Payment payment : payments) {
                if (payment.getMontant() != null) {
                    paid = paid.add(payment.getMontant());
                }
            }

            BigDecimal totalTtc = sale.getSellingPrice();
            BigDecimal totalHt = totalTtc == null
                    ? null
                    : totalTtc.divide(new BigDecimal("1.20"), 2, RoundingMode.HALF_UP);
            BigDecimal vat = totalTtc == null ? null : totalTtc.subtract(totalHt);
            BigDecimal remaining = sale.getSellingPrice() == null ? null : sale.getSellingPrice().subtract(paid);

            pdf.invoiceTable(
                    carDesignation(car),
                    printable(car == null ? null : car.getChassisNumber()),
                    1,
                    SalePdfWriter.plainAmount(totalHt),
                    SalePdfWriter.plainAmount(totalHt));

            pdf.totals(List.of(
                    new String[] {"Total HT", SalePdfWriter.amount(totalHt)},
                    new String[] {"TVA 20%", SalePdfWriter.amount(vat)},
                    new String[] {"Total TTC", SalePdfWriter.amount(totalTtc)},
                    new String[] {"Paiement reçu", SalePdfWriter.amount(paid)},
                    new String[] {"Reste à payer", SalePdfWriter.amount(remaining)},
                    new String[] {"Échéance du solde", printable(date(sale.getDueDate()))}));

            pdf.amountWords("La somme de " + SalePdfWriter.amount(totalTtc));
            pdf.conditions(List.of(
                    "Prix exprimé en Ariary.",
                    "La TVA de 20 % est incluse dans le montant TTC.",
                    "Le solde doit être réglé au plus tard à la date d'échéance."));
            pdf.signatures("Le vendeur", "L'acheteur");
            return pdf.finish();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Impossible de générer le PDF de la facture", exception);
        }
    }

    private String invoiceNumber(Sale sale) {
        return "FACT-" + sale.getId();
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

    private String carDesignation(Car car) {
        if (car == null) {
            return "Non renseigné";
        }
        String name = ((car.getBrand() == null ? "" : car.getBrand().getLibelle() + " ")
                + (car.getNameCar() == null ? "" : car.getNameCar() + " ")
                + (car.getModel() == null ? "" : car.getModel())).trim();
        String fuel = car.getFuelType() == null ? "" : car.getFuelType().getLibelle();
        String mileage = car.getMileage() == null
                ? ""
                : car.getMileage().stripTrailingZeros().toPlainString() + " km";
        String designation = name;
        if (fuel != null && !fuel.isBlank()) {
            designation += (designation.isBlank() ? "" : ". ") + fuel;
        }
        if (!mileage.isBlank()) {
            designation += (designation.isBlank() ? "" : ". ") + mileage;
        }
        return designation.isBlank() ? "Non renseigné" : designation;
    }

    private String date(LocalDate value) {
        return value == null ? null : DATE_FORMAT.format(value);
    }

    private String printable(Object value) {
        return value == null ? "Non renseigné" : value.toString();
    }
}
