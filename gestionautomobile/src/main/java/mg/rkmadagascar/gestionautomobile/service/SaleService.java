package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository repository;
    private final CarRepository carRepository;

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

    @Transactional
    public Sale update(String id, Sale entity) {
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
