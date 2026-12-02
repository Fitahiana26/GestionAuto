package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.StockMovement;
import mg.rkmadagascar.gestionautomobile.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StockMovementService {

    private final StockMovementRepository repository;

    @Transactional(readOnly = true)
    public List<StockMovement> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public StockMovement findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "StockMovement introuvable : " + id));
    }

    @Transactional
    public StockMovement create(StockMovement entity) {
        entity.setId(null);
        return repository.save(entity);
    }

    @Transactional
    public StockMovement update(String id, StockMovement entity) {
        findById(id);
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }


    // Tous les mouvements triés par date
@Transactional(readOnly = true)
public List<StockMovement> findHistorique() {
    return repository.findAllByOrderByMovementDateDesc();
}

// Toutes les entrées
@Transactional(readOnly = true)
public List<StockMovement> findEntrees() {
    return repository.findByMovementTypeId("MVT001");
}

// Toutes les sorties
@Transactional(readOnly = true)
public List<StockMovement> findSorties() {
    return repository.findByMovementTypeId("MVT002");
}

// Historique d'une voiture
@Transactional(readOnly = true)
public List<StockMovement> findHistoriqueByCar(String carId) {
    return repository.findByCarIdOrderByMovementDateDesc(carId);
}

// Historique entre deux dates
@Transactional(readOnly = true)
public List<StockMovement> findHistoriqueByPeriode(
        LocalDate dateDebut,
        LocalDate dateFin
) {
    if (dateDebut == null || dateFin == null) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Les deux dates sont obligatoires");
    }

    if (dateDebut.isAfter(dateFin)) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "La date de début doit précéder la date de fin");
    }

    return repository.findByMovementDateBetweenOrderByMovementDateDesc(
            dateDebut, dateFin);
}
}
