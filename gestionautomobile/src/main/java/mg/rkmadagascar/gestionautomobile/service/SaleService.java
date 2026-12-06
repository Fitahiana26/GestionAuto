package mg.rkmadagascar.gestionautomobile.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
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

    public SaleService(
            SaleRepository repository,
            CarRepository carRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository) {
        this.repository = repository;
        this.carRepository = carRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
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

        Car car = carRepository.findById(carId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Voiture introuvable"));
        if (car.getStatus() != null && "ST003".equals(car.getStatus().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture est déjà vendue");
        }
        if (car.getStatus() == null || car.getStatus().getLibelle() == null
                || !"Disponible".equalsIgnoreCase(car.getStatus().getLibelle().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette voiture n'est pas disponible à la vente");
        }
        BigDecimal finalSellingPrice = sellingPrice == null ? car.getPrice() : sellingPrice;
        if (finalSellingPrice == null || finalSellingPrice.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prix de vente de la voiture doit être défini");
        }

        Sale existingSale = repository.findFirstByCarIdAndUserId(carId, clientId).orElse(null);
        if (existingSale != null) {
            if (paymentRepository.sumMontantBySaleId(existingSale.getId()).signum() == 0) {
                existingSale.setSellingPrice(finalSellingPrice);
                existingSale.setDueDate(dueDate);
                return repository.save(existingSale);
            }
            return existingSale;
        }
        if (repository.existsByCarId(carId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une vente existe déjà pour cette voiture");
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

    @Transactional(readOnly = true)
    public List<Sale> findPaiementsEnRetard() {
        return repository.findPaiementsEnRetard(LocalDate.now());
    }
}
