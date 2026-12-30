package mg.rkmadagascar.gestionautomobile.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SaleService {

    private final SaleRepository repository;
    private final CarRepository carRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final ReservationService reservationService;

    public SaleService(
            SaleRepository repository,
            CarRepository carRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            DocumentRepository documentRepository,
            ReservationService reservationService) {
        this.repository = repository;
        this.carRepository = carRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.reservationService = reservationService;
    }

    @Transactional(readOnly = true)
    public List<Sale> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Sale findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale introuvable : " + id));
    }

    @Transactional
    public Sale create(Sale entity) {
        entity.setId(String.format("SAL%03d", repository.nextIdNumber()));
        return repository.save(entity);
    }

    /**
     * Mise à jour partielle : un champ absent garde sa valeur. Le reste à payer n'est
     * jamais pris dans la requête : il est recalculé à partir des paiements enregistrés.
     */
    @Transactional
    public Sale update(String id, Sale entity) {
        Sale sale = repository.findByIdForUpdate(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale introuvable : " + id));

        requireActive(sale);
        if (entity.getCar() != null && entity.getCar().getId() != null
                && !entity.getCar().getId().equals(sale.getCar().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La voiture d'une vente ne se modifie pas");
        }
        if (entity.getUser() != null && entity.getUser().getId() != null) {
            sale.setUser(userRepository.findById(entity.getUser().getId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client introuvable")));
        }
        if (entity.getDueDate() != null) {
            sale.setDueDate(entity.getDueDate());
        }
        if (entity.getDateOfSale() != null) {
            sale.setDateOfSale(entity.getDateOfSale());
        }
        if (entity.getSellingPrice() != null
                && (sale.getSellingPrice() == null || entity.getSellingPrice().compareTo(sale.getSellingPrice()) != 0)) {
            updateSellingPrice(sale, entity.getSellingPrice());
        }
        return repository.save(sale);
    }

    private void updateSellingPrice(Sale sale, BigDecimal newPrice) {
        if (newPrice.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prix de vente doit être supérieur à zéro");
        }
        if (sale.getRemainingAmount() != null && sale.getRemainingAmount().signum() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vente soldée : le prix ne peut plus être modifié");
        }
        BigDecimal totalPaid = paymentRepository.sumMontantBySaleId(sale.getId());
        if (totalPaid.signum() > 0 && newPrice.compareTo(totalPaid) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le prix doit rester supérieur au montant déjà payé (" + totalPaid + ")");
        }
        sale.setSellingPrice(newPrice);
        sale.setRemainingAmount(totalPaid.signum() == 0 ? null : newPrice.subtract(totalPaid));
    }

    /**
     * Le client renonce après un acompte, une fois la date limite de paiement dépassée : la vente est
     * annulée, l'acompte reste acquis (les paiements sont gardés) et la voiture est remise en vente.
     */
    @Transactional
    public Sale annulerApresAcompte(String id, String reason, String adminEmail) {
        Sale sale = repository.findByIdForUpdate(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable : " + id));
        requireActive(sale);
        BigDecimal paid = paymentRepository.sumMontantBySaleId(id);
        if (paid.signum() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aucun acompte n'a été versé pour cette vente");
        }
        BigDecimal remaining = sale.getRemainingAmount() != null
                ? sale.getRemainingAmount() : sale.getSellingPrice().subtract(paid);
        if (remaining.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette vente est entièrement payée : elle ne peut pas être annulée");
        }
        if (sale.getDueDate() != null && !sale.getDueDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'annulation est possible seulement après la date limite de paiement ("
                            + sale.getDueDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ")");
        }
        sale.setRemainingAmount(remaining);
        sale.setCancelledAt(LocalDateTime.now());
        sale.setCancelReason(reason.trim());
        sale.setCancelledBy(adminEmail);
        reservationService.annulerReservationsConfirmees(sale.getCar(), sale.getUser().getId());
        return repository.save(sale);
    }

    static void requireActive(Sale sale) {
        if (sale.getCancelledAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La vente " + sale.getId() + " est annulée");
        }
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        // Les paiements et documents référencent la vente : la supprimer violerait les clés étrangères (erreur 500).
        if (paymentRepository.existsBySaleId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette vente a des paiements enregistrés : elle ne peut pas être supprimée");
        }
        if (!documentRepository.findAllBySaleId(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette vente a des documents : supprimez-les avant de supprimer la vente");
        }
        repository.deleteById(id);
    }

    @Transactional
    public Sale creerVente(String carId, String clientId, LocalDate dueDate) {
        return creerVente(carId, clientId, dueDate, null);
    }

    @Transactional
    public Sale creerVente(String carId, String clientId, LocalDate dueDate, BigDecimal sellingPrice) {
        if (carId == null || carId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'identifiant de la voiture est obligatoire");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'identifiant du client est obligatoire");
        }
        if (dueDate == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date limite de paiement est obligatoire");
        }
        if (dueDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date limite ne peut pas être dans le passé");
        }

        User client = userRepository.findById(clientId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));
        if (client.getRole() == null || !"CLIENT".equalsIgnoreCase(client.getRole().getLibelle())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La vente doit être associée à un compte client");
        }

        // Verrouillée jusqu'à la fin : si deux clients versent un acompte en même temps, le second attend
        // puis est refusé, car il voit la vente du premier.
        Car car = carRepository.findByIdForUpdate(carId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Voiture introuvable"));
        // Une voiture réservée (statut "Réservé") se vend aussi : seules les voitures vendues ou archivées sont refusées.
        String carStatusId = car.getStatus() == null ? null : car.getStatus().getId();
        if ("ST003".equals(carStatusId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà vendue");
        }
        if ("ST007".equals(carStatusId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture n'est plus proposée à la vente");
        }
        BigDecimal finalSellingPrice = sellingPrice == null ? car.getPrice() : sellingPrice;
        if (finalSellingPrice == null || finalSellingPrice.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prix de vente de la voiture doit être défini");
        }

        Sale existingSale = repository.findFirstByCarIdAndUserIdAndCancelledAtIsNull(carId, clientId).orElse(null);
        if (existingSale != null) {
            if (paymentRepository.sumMontantBySaleId(existingSale.getId()).signum() == 0) {
                existingSale.setSellingPrice(finalSellingPrice);
                existingSale.setDueDate(dueDate);
                return repository.save(existingSale);
            }
            return existingSale;
        }
        // Plusieurs clients peuvent réserver la même voiture, mais elle n'est vendue qu'une fois :
        // le premier acompte l'emporte. La vente d'un autre client encore sans paiement ni document
        // n'est qu'un brouillon abandonné : elle est supprimée (sa réservation, elle, reste inchangée).
        for (Sale other : repository.findByCarIdAndCancelledAtIsNull(carId)) {
            if (paymentRepository.existsBySaleId(other.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un autre client a déjà versé un acompte pour cette voiture (vente " + other.getId() + ")");
            }
            // Contrat et facture PDF générés par l'application se regénèrent : ils partent avec le brouillon.
            // Un document téléversé (pièce du client...) n'est jamais supprimé ici : il bloque.
            List<Document> documents = documentRepository.findAllBySaleId(other.getId());
            if (documents.stream().anyMatch(document -> !isGeneratedPdf(document))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La vente " + other.getId() + " d'un autre client a déjà des documents pour cette voiture");
            }
            documentRepository.deleteAll(documents);
            repository.delete(other);
        }

        Sale sale = new Sale();
        sale.setId(String.format("SAL%03d", repository.nextIdNumber()));
        sale.setCar(car);
        sale.setSellingPrice(finalSellingPrice);
        sale.setDateOfSale(LocalDate.now());
        sale.setDueDate(dueDate);
        sale.setRemainingAmount(null);
        sale.setUser(client);

        return repository.save(sale);
    }

    private static boolean isGeneratedPdf(Document document) {
        String name = document.getName();
        return "application/pdf".equals(document.getContentType()) && name != null
                && (name.startsWith("contrat-vente-") || name.startsWith("facture-"));
    }

    @Transactional(readOnly = true)
    public List<Sale> findPaiementsEnRetard() {
        return repository.findPaiementsEnRetard(LocalDate.now());
    }
}
