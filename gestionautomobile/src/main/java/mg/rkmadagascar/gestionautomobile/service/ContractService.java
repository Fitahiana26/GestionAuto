package mg.rkmadagascar.gestionautomobile.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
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
        document.setUser(sale.getUser());
        document.setName(fileName);
        document.setContentType(PDF_CONTENT_TYPE);
        document.setDateDoc(LocalDate.now());
        document.setDocument(Base64.getEncoder().encodeToString(generatePdf(entreprise, sale, payments)));

        return toSummary(documentRepository.save(document));
    }

    /** Articles du contrat : à adapter avec le texte juridique définitif. {0} = numéro de vente. */
    private static final List<String[]> ARTICLES = List.of(
            new String[] {"Article 1 - Objet",
                    "Le vendeur vend à l'acheteur, qui l'accepte, le véhicule décrit ci-dessus."},
            new String[] {"Article 2 - Prix et modalités de paiement",
                    "Le prix de vente est celui indiqué dans la section Vente. L'acheteur le règle selon les paiements "
                            + "enregistrés, le solde éventuel devant être payé au plus tard à la date d'échéance."},
            new String[] {"Article 3 - Transfert de propriété",
                    "La propriété du véhicule est transférée à l'acheteur après paiement intégral du prix."},
            new String[] {"Article 4 - État du véhicule",
                    "L'acheteur déclare avoir examiné le véhicule et le prendre dans l'état où il se trouve à la vente."},
            new String[] {"Article 5 - Retard de paiement",
                    "En cas de non-paiement du solde à l'échéance, le vendeur peut mettre l'acheteur en demeure de payer."},
            new String[] {"Article 6 - Litiges",
                    "Tout litige relève, à défaut d'accord amiable, des tribunaux compétents de Madagascar."});

    private byte[] generatePdf(Entreprise entreprise, Sale sale, List<Payment> payments) {
        try (SalePdfWriter pdf = new SalePdfWriter()) {
            pdf.title("CONTRAT DE VENTE DE VÉHICULE", "Vente n° " + printable(sale.getId()));

            pdf.section("Le vendeur");
            pdf.row("Entreprise", printable(entreprise.getName()));
            pdf.row("Adresse", printable(entreprise.getAddress()));
            pdf.row("NIF / STAT", printable(entreprise.getNif()) + " / " + printable(entreprise.getStat()));

            pdf.section("L'acheteur");
            User buyer = sale.getUser();
            pdf.row("Nom", clientName(sale));
            pdf.row("CIN", printable(buyer == null ? null : buyer.getCin()));
            pdf.row("Adresse", printable(buyer == null ? null : buyer.getAddress()));
            pdf.row("Téléphone", printable(buyer == null ? null : buyer.getContact()));
            pdf.row("Email", printable(buyer == null ? null : buyer.getEmail()));

            pdf.section("Le véhicule");
            Car car = sale.getCar();
            pdf.row("Marque", printable(car == null || car.getBrand() == null ? null : car.getBrand().getLibelle()));
            pdf.row("Nom", printable(car == null ? null : car.getNameCar()));
            pdf.row("Modèle", printable(car == null ? null : car.getModel()));
            pdf.row("Année", printable(car == null ? null : car.getYears()));
            pdf.row("Couleur", printable(car == null ? null : car.getColor()));
            pdf.row("Immatriculation", printable(car == null ? null : car.getRegistrationNumber()));
            pdf.row("N° de châssis", printable(car == null ? null : car.getChassisNumber()));
            pdf.row("Kilométrage", car == null || car.getMileage() == null ? "Non renseigné" : car.getMileage().stripTrailingZeros().toPlainString() + " km");
            pdf.row("Énergie", printable(car == null || car.getFuelType() == null ? null : car.getFuelType().getLibelle()));
            pdf.row("Puissance", printable(car == null ? null : car.getPuissance()));

            pdf.section("La vente");
            pdf.row("N° de vente", printable(sale.getId()));
            pdf.row("Date de vente", printable(sale.getDateOfSale() == null ? null : DATE_FORMAT.format(sale.getDateOfSale())));
            pdf.row("Prix de vente", SalePdfWriter.amount(sale.getSellingPrice()));
            pdf.row("Échéance", printable(sale.getDueDate() == null ? null : DATE_FORMAT.format(sale.getDueDate())));

            pdf.section("Paiements enregistrés");
            if (payments.isEmpty()) {
                pdf.paragraph("Aucun paiement enregistré.");
            }
            for (Payment payment : payments) {
                pdf.paragraph(printable(payment.getDatePayment() == null ? null : PAYMENT_DATE_FORMAT.format(payment.getDatePayment()))
                        + "  -  " + SalePdfWriter.amount(payment.getMontant()) + "  -  "
                        + printable(payment.getPaymentCategory() == null ? null : payment.getPaymentCategory().getPaymentCategory())
                        + "  -  Réf. " + printable(payment.getReferencePayment()));
            }

            BigDecimal paid = payments.stream()
                    .map(Payment::getMontant)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            pdf.space(8);
            pdf.total("Total payé", SalePdfWriter.amount(paid));
            pdf.total("Reste à payer", SalePdfWriter.amount(
                    sale.getSellingPrice() == null ? null : sale.getSellingPrice().subtract(paid)));

            pdf.section("Conditions");
            for (String[] article : ARTICLES) {
                pdf.heading(article[0]);
                pdf.paragraph(article[1]);
            }

            pdf.space(20);
            pdf.paragraph("Fait à ______________________, le ____ / ____ / ________");
            pdf.space(24);
            pdf.paragraph("Signature du vendeur                                             Signature de l'acheteur");
            return pdf.finish();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Impossible de générer le contrat PDF", exception);
        }
    }

    private String clientName(Sale sale) {
        if (sale.getUser() == null) {
            return "Non renseigné";
        }
        String firstName = sale.getUser().getFirstName();
        String name = sale.getUser().getName();
        String full = ((firstName == null ? "" : firstName + " ") + (name == null ? "" : name)).trim();
        return full.isEmpty() ? "Non renseigné" : full;
    }

    private String printable(Object value) {
        return value == null ? "Non renseigné" : value.toString();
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
}
