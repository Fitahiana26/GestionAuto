package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository repository;
    private final CarRepository carRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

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
        entity.setId(null);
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

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    @Transactional
public Sale creerVente(String carId, LocalDate dueDate) {

    // 1. Vérifier que la voiture existe
    Car car = carRepository.findById(carId)
            .orElseThrow(() ->
                    new RuntimeException("Voiture introuvable"));

    // 2. Vérifier la date limite
    if (dueDate == null) {
        throw new RuntimeException(
                "La date limite de paiement est obligatoire"
        );
    }

    if (dueDate.isBefore(LocalDate.now())) {
        throw new RuntimeException(
                "La date limite ne peut pas être dans le passé"
        );
    }

    // 3. Vérifier que la voiture n'est pas déjà vendue
    if ("ST003".equals(car.getStatus().getId())) {
        throw new RuntimeException(
                "Cette voiture est déjà vendue"
        );
    }

    // 4. Vérifier qu'aucune vente n'existe déjà
    if (repository.existsByCarId(carId)) {
        throw new RuntimeException(
                "Une vente existe déjà pour cette voiture"
        );
    }

    // 5. Créer la vente
    Sale sale = new Sale();

    sale.setCar(car);
    sale.setSellingPrice(car.getPrice());
    sale.setDateOfSale(LocalDate.now());
    sale.setDueDate(dueDate);
    sale.setRemainingAmount(null);

    // 6. Enregistrer
    return repository.save(sale);
    }

    @Transactional(readOnly = true)
    public List<Sale> findPaiementsEnRetard() {
        return repository.findPaiementsEnRetard(LocalDate.now());
    }
}
