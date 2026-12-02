package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.dto.PaymentDetailDTO;
import mg.rkmadagascar.gestionautomobile.dto.PaymentRequest;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.entity.PaymentCategory;
import mg.rkmadagascar.gestionautomobile.entity.PaymentStatus;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.StockMovement;
import mg.rkmadagascar.gestionautomobile.entity.MovementType;
import mg.rkmadagascar.gestionautomobile.repository.StockMovementRepository;
import mg.rkmadagascar.gestionautomobile.repository.MovementTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentCategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentStatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository repository;
    private final SaleRepository saleRepository;
    private final PaymentStatusRepository paymentStatusRepository;
    private final PaymentCategoryRepository paymentCategoryRepository;
    private final StatusRepository statusRepository;
    private final StockMovementRepository stockMovementRepository;
private final MovementTypeRepository movementTypeRepository;


    @Transactional(readOnly = true)
    public List<Payment> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Payment findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment introuvable : " + id));
    }

    @Transactional
    public Payment create(Payment entity) {
        entity.setId(null);
        return repository.save(entity);
    }

    @Transactional
    public Payment update(String id, Payment entity) {
        findById(id);
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }


    @Transactional
    public Payment enregistrerPaiement(PaymentRequest request) {

        // 1. Récupérer la vente
        Sale sale = saleRepository.findById(request.saleId())
                .orElseThrow(() ->
                        new RuntimeException("Vente introuvable"));

        // 2. Vérifier le montant
        if (request.montant() == null ||
                request.montant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "Le montant doit être supérieur à zéro");
        }

        // 3. Initialiser le montant restant si c'est le premier paiement
        BigDecimal remaining = sale.getRemainingAmount();

        if (remaining == null) {
            remaining = sale.getSellingPrice();
        }

        // 4. Vérifier que le paiement ne dépasse pas le reste
        if (request.montant().compareTo(remaining) > 0) {
            throw new RuntimeException(
                    "Le montant dépasse le reste à payer : " + remaining);
        }

        // 5. Calculer le nouveau montant restant
        BigDecimal nouveauReste = remaining.subtract(request.montant());

        // 6. Déterminer le statut du paiement
        String libelleStatut = nouveauReste.compareTo(BigDecimal.ZERO) == 0
                ? "TOTALITE"
                : "PARTIEL";

        PaymentStatus paymentStatus =
                paymentStatusRepository.findByLibelleIgnoreCase(libelleStatut)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Statut de paiement introuvable : "
                                                + libelleStatut));

        // 7. Récupérer la catégorie de paiement
        PaymentCategory paymentCategory =
                paymentCategoryRepository.findById(
                        request.paymentCategoryId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Catégorie de paiement introuvable"));

        // 8. Créer le paiement
        Payment payment = new Payment();

        payment.setSale(sale);
        payment.setMontant(request.montant());

        payment.setDatePayment(
                request.datePayment() != null
                        ? request.datePayment()
                        : LocalDateTime.now()
        );

        payment.setReferencePayment(request.referencePayment());
        payment.setPaymentStatus(paymentStatus);
        payment.setPaymentCategory(paymentCategory);

        repository.save(payment);

        // 9. Mettre à jour le reste à payer
        sale.setRemainingAmount(nouveauReste);
        saleRepository.save(sale);

        // 10. Si le paiement est intégral
            if (nouveauReste.compareTo(BigDecimal.ZERO) == 0) {

        // Changer le statut de la voiture
            Status statusVendu = statusRepository.findById("ST003")
                .orElseThrow(() ->
                    new RuntimeException("Statut Vendu introuvable"));

                sale.getCar().setStatus(statusVendu);

        // Récupérer le type de mouvement SORTIE
            MovementType mouvementSortie =
            movementTypeRepository.findByMovementTypeIgnoreCase("MVT002")
                    .orElseThrow(() ->
                            new RuntimeException("Type de mouvement SORTIE introuvable"));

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

    @Transactional(readOnly = true)
    public List<Payment> listerPaiements() {
        return repository.findAllByOrderByDatePaymentDesc();
    }

    @Transactional(readOnly = true)
public PaymentDetailDTO getDetailPaiementVente(String saleId) {

    Sale sale = saleRepository.findById(saleId)
            .orElseThrow(() ->
                    new RuntimeException("Vente introuvable"));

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

    return new PaymentDetailDTO(
            sale.getId(),

            user.getId(),
            user.getName(),
            user.getFirstName(),
            user.getContact(),
            user.getAddress(),
            user.getEmail(),

            sale.getCar().getId(),
            sale.getCar().getBrand() + " " + sale.getCar().getModel(),
            sale.getCar().getRegistrationNumber(),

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
