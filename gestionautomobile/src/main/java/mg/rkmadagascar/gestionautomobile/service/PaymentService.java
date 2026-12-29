package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.dto.PaymentDetailDTO;
import mg.rkmadagascar.gestionautomobile.dto.PaymentListItemDTO;
import mg.rkmadagascar.gestionautomobile.dto.PaymentRequest;
import mg.rkmadagascar.gestionautomobile.dto.ReservationDepositRequest;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.entity.PaymentCategory;
import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.entity.PaymentStatus;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.StockMovement;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.MovementType;
import mg.rkmadagascar.gestionautomobile.repository.StockMovementRepository;
import mg.rkmadagascar.gestionautomobile.repository.MovementTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentCategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentStatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.ReservationRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    /** Libellés acceptés pour un paiement qui solde la vente (le premier est créé s'il manque). */
    private static final List<String> FULL_PAYMENT_LABELS = List.of("TOTALITE", "Paye", "Payé");
    /** Libellés acceptés pour un paiement partiel (le premier est créé s'il manque). */
    private static final List<String> PARTIAL_PAYMENT_LABELS = List.of("PARTIEL", "Partiel");

    private final PaymentRepository repository;
    private final SaleRepository saleRepository;
    private final PaymentStatusRepository paymentStatusRepository;
    private final PaymentCategoryRepository paymentCategoryRepository;
    private final StatusRepository statusRepository;
    private final StockMovementRepository stockMovementRepository;
    private final MovementTypeRepository movementTypeRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationService reservationService;
    private final SaleService saleService;
    private final PaymentFileStorageService fileStorage;

    @Transactional(readOnly = true)
    public List<Payment> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Payment findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public Path findJustificatif(String id) {
        Path file = fileStorage.find(findById(id).getJustificatifUrl());
        if (file == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Justificatif introuvable");
        }
        return file;
    }

    @Transactional
    public Payment create(Payment entity) {
        entity.setId(String.format("PAY%03d", repository.nextIdNumber()));
        return repository.save(entity);
    }

    /**
     * Seuls la référence, la date et la catégorie se modifient. Le montant et la vente
     * sont figés, sinon le reste à payer deviendrait faux : pour corriger un montant,
     * supprimer le paiement puis en enregistrer un nouveau.
     */
    @Transactional
    public Payment update(String id, Payment entity) {
        Payment existing = findById(id);
        if (entity.getMontant() != null
                && (existing.getMontant() == null || entity.getMontant().compareTo(existing.getMontant()) != 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant d'un paiement ne se modifie pas : supprimez-le et enregistrez-en un nouveau");
        }
        if (entity.getSale() != null && entity.getSale().getId() != null
                && !entity.getSale().getId().equals(existing.getSale().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La vente d'un paiement ne se modifie pas");
        }
        if (entity.getReferencePayment() != null) {
            existing.setReferencePayment(entity.getReferencePayment());
        }
        if (entity.getDatePayment() != null) {
            existing.setDatePayment(entity.getDatePayment());
        }
        if (entity.getPaymentCategory() != null && entity.getPaymentCategory().getId() != null) {
            existing.setPaymentCategory(paymentCategoryRepository.findById(entity.getPaymentCategory().getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Catégorie de paiement introuvable")));
        }
        return repository.save(existing);
    }

    /** Supprime un paiement et remet à jour le reste à payer de la vente. */
    @Transactional
    public void delete(String id) {
        Payment payment = findById(id);
        Sale sale = saleRepository.findByIdForUpdate(payment.getSale().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable"));
        if (sale.getRemainingAmount() != null && sale.getRemainingAmount().signum() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vente soldée : ses paiements ne peuvent plus être supprimés");
        }
        BigDecimal paidWithoutThisOne = repository.sumMontantBySaleId(sale.getId())
                .subtract(payment.getMontant() == null ? BigDecimal.ZERO : payment.getMontant());
        repository.delete(payment);
        fileStorage.delete(payment.getJustificatifUrl());
        if (sale.getSellingPrice() != null) {
            sale.setRemainingAmount(paidWithoutThisOne.signum() == 0
                    ? null
                    : sale.getSellingPrice().subtract(paidWithoutThisOne));
            saleRepository.save(sale);
        }
    }

    @Transactional
    public Payment enregistrerPaiement(PaymentRequest request, MultipartFile justificatif) {

        // DEBUG temporaire : à retirer après le test
        System.out.println("REQUEST = " + request);
        System.out.println("JUSTIFICATIF = " + (justificatif == null ? "null" : justificatif.getOriginalFilename()));

        if (request == null || isBlank(request.saleId()) || isBlank(request.paymentCategoryId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La vente et la catégorie de paiement sont obligatoires");
        }

        // 1. Récupérer la vente en la verrouillant : deux paiements simultanés sur la
        //    même vente sont traités l'un après l'autre (pas de double encaissement du reste).
        Sale sale = saleRepository.findByIdForUpdate(request.saleId())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable"));

        if (request.reservationId() != null && !request.reservationId().isBlank()) {
            Reservation reservation = reservationRepository.findById(request.reservationId())
                    .orElseThrow(() ->
                            new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
            if (reservation.getStatus() == null || !"ST009".equals(reservation.getStatus().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Cette réservation n'est plus en attente de paiement");
            }
            if (!reservation.getCar().getId().equals(sale.getCar().getId())
                    || !reservation.getUser().getId().equals(sale.getUser().getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La vente ne correspond pas à la réservation");
            }
        }

        // 2. Vérifier le montant
        if (request.montant() == null ||
                request.montant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant doit être supérieur à zéro");
        }

        // 3. Initialiser le montant restant. Les anciennes ventes peuvent avoir des
        // paiements historiques mais aucun remaining_amount : leur reste doit être
        // déduit du total déjà payé, sans jamais devenir négatif.
        BigDecimal remaining = sale.getRemainingAmount();

        if (remaining == null) {
            if (sale.getSellingPrice() == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le prix de vente n'est pas renseigné");
            }
            BigDecimal totalPaid = repository.sumMontantBySaleId(sale.getId());
            remaining = sale.getSellingPrice().subtract(totalPaid);
            if (remaining.signum() < 0) {
                remaining = BigDecimal.ZERO;
            }
        }

        // 4. Vérifier que le paiement ne dépasse pas le reste
        if (request.montant().compareTo(remaining) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant dépasse le reste à payer : " + remaining);
        }

        // 5. Calculer le nouveau montant restant
        BigDecimal nouveauReste = remaining.subtract(request.montant());

        // 6. Déterminer le statut du paiement
        PaymentStatus paymentStatus = nouveauReste.compareTo(BigDecimal.ZERO) == 0
                ? findOrCreatePaymentStatus(FULL_PAYMENT_LABELS)
                : findOrCreatePaymentStatus(PARTIAL_PAYMENT_LABELS);

        // 7. Récupérer la catégorie de paiement
        PaymentCategory paymentCategory =
                paymentCategoryRepository.findById(
                        request.paymentCategoryId())
                        .orElseThrow(() ->
                                new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                        "Mode de paiement introuvable"));

        // 7b. Règles du mode de paiement (référence / image obligatoires ou non)
        PaymentRules.valider(paymentCategory.getId(), request.referencePayment(),
                justificatif != null && !justificatif.isEmpty());
        String justificatifUrl = sauvegarderJustificatif(justificatif);

        // 8. Créer le paiement
        Payment payment = new Payment();
        payment.setId(String.format("PAY%03d", repository.nextIdNumber()));

        payment.setSale(sale);
        payment.setMontant(request.montant());

        payment.setDatePayment(
                request.datePayment() != null
                        ? request.datePayment()
                        : LocalDateTime.now()
        );

        payment.setReferencePayment(request.referencePayment());
        payment.setJustificatifUrl(justificatifUrl);
        payment.setPaymentStatus(paymentStatus);
        payment.setPaymentCategory(paymentCategory);

        repository.save(payment);
        if (request.reservationId() != null && !request.reservationId().isBlank()) {
            repository.flush();
        }

        // 9. Mettre à jour le reste à payer
        sale.setRemainingAmount(nouveauReste);
        saleRepository.save(sale);

        if (request.reservationId() != null && !request.reservationId().isBlank()) {
            reservationService.confirmerReservation(request.reservationId());
        }

        // Acompte versé (paiement partiel) : la voiture passe "Réservé" (ST002) dans la table car,
        // même si le paiement n'est pas lié à une réservation. Elle sort ainsi du catalogue.
        if (nouveauReste.compareTo(BigDecimal.ZERO) > 0 && sale.getCar() != null) {
            String carStatusId = sale.getCar().getStatus() == null ? null : sale.getCar().getStatus().getId();
            if (!ReservationService.RESERVED_CAR_STATUS_ID.equals(carStatusId)
                    && !"ST003".equals(carStatusId)) {
                Status statusReserve = statusRepository.findById(ReservationService.RESERVED_CAR_STATUS_ID)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                                "Statut Réservé (ST002) introuvable dans la table status"));
                sale.getCar().setStatus(statusReserve);
            }
        }

        // 10. Si le paiement est intégral
        if (nouveauReste.compareTo(BigDecimal.ZERO) == 0) {

            // Changer le statut de la voiture
            Status statusVendu = statusRepository.findById("ST003")
                    .orElseThrow(() ->
                            new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                                    "Statut Vendu (ST003) introuvable dans la table status"));

            sale.getCar().setStatus(statusVendu);

            // Récupérer le type de mouvement SORTIE
            MovementType mouvementSortie =
                    movementTypeRepository.findById("MVT002")
                            .orElseThrow(() ->
                                    new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                                            "Type de mouvement SORTIE (MVT002) introuvable"));

            // Créer le mouvement de stock
            StockMovement mouvement = new StockMovement();

            mouvement.setCar(sale.getCar());
            mouvement.setQuantity(1);
            mouvement.setMovementDate(
                    payment.getDatePayment().toLocalDate()
            );
            mouvement.setObservation("Sortie de stock - vente payée intégralement");
            mouvement.setMovementType(mouvementSortie);

            // À compléter avec l'utilisateur responsable
            mouvement.setUser(sale.getUser());

            stockMovementRepository.save(mouvement);
        }

        return payment;
    }

    /**
     * Acompte d'une réservation : la vente et le paiement sont enregistrés dans la même transaction.
     * Si le paiement échoue (montant invalide, réservation expirée, autre acompte déjà versé...),
     * la vente est annulée avec lui : aucune vente sans paiement ne reste en base.
     */
    @Transactional
    public Payment enregistrerAcompteAvecVente(ReservationDepositRequest request, MultipartFile justificatif) {
        if (request == null || isBlank(request.reservationId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La réservation est obligatoire");
        }
        if (isBlank(request.paymentCategoryId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mode de paiement est obligatoire");
        }
        if (request.montant() == null || request.montant().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être supérieur à zéro");
        }
        Reservation reservation = reservationRepository.findById(request.reservationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
        if (reservation.getCar() == null || reservation.getUser() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La réservation doit avoir un client et une voiture");
        }

        Sale sale = saleService.creerVente(reservation.getCar().getId(), reservation.getUser().getId(),
                request.dueDate(), request.sellingPrice());

        return enregistrerPaiement(new PaymentRequest(sale.getId(), request.montant(), request.datePayment(),
                request.referencePayment(), request.paymentCategoryId(), reservation.getId()), justificatif);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Enregistre l'image ; si la transaction est annulée ensuite, le fichier est supprimé. */
    private String sauvegarderJustificatif(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String url;
        try {
            url = fileStorage.save(file);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    fileStorage.delete(url);
                }
            }
        });
        return url;
    }

    /**
     * Statut de paiement retrouvé par son libellé. Les bases n'ont pas toutes les mêmes libellés
     * ("TOTALITE" ou "Paye", "PARTIEL" ou "Partiel") : un statut absent est créé au lieu de
     * provoquer une erreur 500 au moment d'encaisser.
     */
    private PaymentStatus findOrCreatePaymentStatus(List<String> labels) {
        for (String label : labels) {
            var existing = paymentStatusRepository.findByLibelleIgnoreCase(label);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        PaymentStatus created = new PaymentStatus();
        created.setLibelle(labels.get(0));
        return paymentStatusRepository.save(created);
    }

    @Transactional(readOnly = true)
    public List<PaymentListItemDTO> listerPaiements() {
        return repository.findAllByOrderByDatePaymentDesc().stream()
                .map(payment -> new PaymentListItemDTO(
                        payment.getId(),
                        payment.getSale().getId(),
                        payment.getMontant(),
                        payment.getDatePayment(),
                        payment.getReferencePayment(),
                        payment.getPaymentStatus().getLibelle(),
                        payment.getPaymentCategory().getPaymentCategory(),
                        payment.getJustificatifUrl()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentDetailDTO getDetailPaiementVente(String saleId) {

    Sale sale = saleRepository.findById(saleId)
            .orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable : " + saleId));
    if (sale.getUser() == null || sale.getCar() == null) {
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La vente " + saleId + " n'a pas de client ou de voiture associé");
    }

    List<Payment> payments =
            repository.findBySaleIdOrderByDatePaymentAsc(saleId);

    List<PaymentDetailDTO.PaymentLineDTO> lignes = payments.stream()
            .map(payment -> new PaymentDetailDTO.PaymentLineDTO(
                    payment.getId(),
                    payment.getMontant(),
                    payment.getDatePayment(),
                    payment.getReferencePayment(),
                    payment.getPaymentStatus().getLibelle(),
                    payment.getPaymentCategory().getPaymentCategory()
            ))
            .toList();

    BigDecimal totalPaid = payments.stream()
            .map(Payment::getMontant)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    User user = sale.getUser();
    Car car = sale.getCar();

    String carName = ((car.getBrand() == null ? "" : car.getBrand().getLibelle() + " ")
            + (car.getModel() == null ? "" : car.getModel())).trim();

    return new PaymentDetailDTO(
            sale.getId(),

            user.getId(),
            user.getName(),
            user.getFirstName(),
            user.getContact(),
            user.getAddress(),
            user.getEmail(),

            car.getId(),
            carName,

            sale.getSellingPrice(),
            totalPaid,
            sale.getRemainingAmount() != null
                    ? sale.getRemainingAmount()
                    : sale.getSellingPrice(),

            sale.getDateOfSale(),
            sale.getDueDate(),

            lignes
    );
}
    
}