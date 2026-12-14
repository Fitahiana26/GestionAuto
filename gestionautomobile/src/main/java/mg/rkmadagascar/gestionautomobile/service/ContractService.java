package mg.rkmadagascar.gestionautomobile.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContractService {

    private static final String CONTRACT_PREFIX = "contrat-vente-";
    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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

    /** Articles du contrat : texte juridique à valider par l'entreprise. */
    private static final List<String[]> ARTICLES = List.of(
            new String[] {"Article 1 - Désignation du véhicule",
                    "Le vendeur cède à l'acheteur, qui accepte, le véhicule décrit ci-dessus."},
            new String[] {"Article 2 - Prix de vente",
                    "La présente vente est consentie et acceptée moyennant le prix indiqué dans la section Prix de vente."},
            new String[] {"Article 3 - Modalités de paiement",
                    "Le prix est payé selon les modalités enregistrées. Le vendeur reconnaît avoir reçu les paiements "
                            + "mentionnés ci-dessous et la remise du véhicule intervient selon les conditions convenues."},
            new String[] {"Article 4 - État du véhicule",
                    "Le véhicule est vendu dans l'état où il se trouve. L'acheteur déclare l'avoir examiné et "
                            + "l'avoir trouvé conforme à ses attentes."},
            new String[] {"Article 5 - Transfert de propriété",
                    "Le transfert de propriété et des risques intervient après paiement intégral du prix convenu."},
            new String[] {"Article 6 - Formalités",
                    "Chaque partie s'engage à accomplir les formalités administratives nécessaires au transfert "
                            + "du véhicule et à conserver une copie du présent contrat."});

    private byte[] generatePdf(Entreprise entreprise, Sale sale, List<Payment> payments) {
        try (SalePdfWriter pdf = new SalePdfWriter()) {
            pdf.header(
                    printable(entreprise.getName()),
                    "Contrat de vente de véhicule",
                    "CONTRAT N°",
                    "RC-" + printable(sale.getId()),
                    DATE_FORMAT.format(LocalDate.now()),
                    null,
                    entreprise.getLogo());
            pdf.centeredTitle("CONTRAT DE VENTE DE VÉHICULE D'OCCASION", "entre les soussignés");

            User buyer = sale.getUser();
            pdf.parties(
                    "Le vendeur",
                    printable(entreprise.getName()),
                    List.of(
                            printable(entreprise.getAddress()),
                            "NIF : " + printable(entreprise.getNif()),
                            "STAT : " + printable(entreprise.getStat())),
                    "L'acheteur",
                    clientName(sale),
                    List.of(
                            "CIN : " + printable(buyer == null ? null : buyer.getCin()),
                            printable(buyer == null ? null : buyer.getAddress()),
                            "Téléphone : " + printable(buyer == null ? null : buyer.getContact()),
                            "Email : " + printable(buyer == null ? null : buyer.getEmail())));

            pdf.section("Article 1 - Désignation du véhicule");
            pdf.paragraph(ARTICLES.get(0)[1]);
            Car car = sale.getCar();
            pdf.infoTable(List.of(
                    new String[] {"Marque et modèle",
                            carName(car)},
                    new String[] {"Année / mise en circulation",
                            printable(car == null ? null : car.getYears())},
                    new String[] {"Immatriculation",
                            printable(car == null ? null : car.getRegistrationNumber())},
                    new String[] {"N° de châssis",
                            printable(car == null ? null : car.getChassisNumber())},
                    new String[] {"Kilométrage compteur",
                            car == null || car.getMileage() == null
                                    ? "Non renseigné"
                                    : car.getMileage().stripTrailingZeros().toPlainString() + " km"},
                    new String[] {"Couleur",
                            printable(car == null ? null : car.getColor())},
                    new String[] {"Énergie / puissance",
                            printable(car == null || car.getFuelType() == null ? null : car.getFuelType().getLibelle())
                                    + " / " + printable(car == null ? null : car.getPuissance())}));

            pdf.section("Article 2 - Prix de vente");
            pdf.paragraph("La présente vente est consentie et acceptée moyennant le prix de :");
            pdf.highlight("Montant à saisir", SalePdfWriter.amount(sale.getSellingPrice()));

            pdf.section("Article 3 - Modalités de paiement");
            pdf.paragraph(ARTICLES.get(2)[1]);

            for (String[] article : ARTICLES) {
                if (article[0].startsWith("Article 1") || article[0].startsWith("Article 2")
                        || article[0].startsWith("Article 3")) {
                    continue;
                }
                pdf.section(article[0]);
                pdf.paragraph(article[1]);
            }

            pdf.paragraph("Fait à Antananarivo, le " + DATE_FORMAT.format(LocalDate.now()));
            pdf.signatures("Le vendeur", "L'acheteur");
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

    private String carName(Car car) {
        if (car == null) {
            return "Non renseigné";
        }
        String name = ((car.getBrand() == null ? "" : car.getBrand().getLibelle() + " ")
                + (car.getNameCar() == null ? "" : car.getNameCar() + " ")
                + (car.getModel() == null ? "" : car.getModel())).trim();
        return name.isEmpty() ? "Non renseigné" : name;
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
