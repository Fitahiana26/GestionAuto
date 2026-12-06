package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Expence;
import mg.rkmadagascar.gestionautomobile.entity.ExpenseCategory;
import mg.rkmadagascar.gestionautomobile.repository.ExpenceRepository;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.ExpenseCategoryRepository;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseCarTotal;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenceService {

    private final ExpenceRepository repository;
    private final CarRepository carRepository;
    private final ExpenseCategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<Expence> findAll() {
        return repository.findAll();
    }

    @Transactional
    public Expence create(Expence entity) {
        entity.setId(null);
        return repository.save(entity);
    }

    @Transactional
    public Expence update(String id, Expence entity) {
        findById(id);
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    

    @Transactional(readOnly = true)
    public Expence findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Expence introuvable : " + id));
    }

    @Transactional
    public Expence create(ExpenseRequest request) {

        Car car = null;
        if (request.idCar() != null && !request.idCar().isBlank()) {
            car = carRepository.findById(request.idCar())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Voiture introuvable"));
        }

        ExpenseCategory category = categoryRepository
                .findById(request.idExpenseCategory())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Catégorie introuvable"));

        Expence entity = new Expence();

        entity.setAmount(request.amount());
        entity.setExpenceDate(request.expenceDate());
        entity.setDescription(request.description());
        entity.setNoticed(request.noticed());
        entity.setCar(car);
        entity.setExpenseCategory(category);

        return repository.save(entity);
    }



@Transactional(readOnly = true)
public List<Expence> findByFilters(
        String id,
        BigDecimal amount,
        LocalDate dateStart,
        LocalDate dateEnd,
        String description,
        String noticed,
        String idCar,
        String idExpenseCategory
) {
    return repository.findByFilters(
            id,
            amount,
            dateStart,
            dateEnd,
            description,
            noticed,
            idCar,
            idExpenseCategory
    );
}
 
@Transactional(readOnly = true)
public List<ExpenseCarTotal> getTotalExpenseByCar() {

    List<Object[]> results = repository.getTotalExpenseByCar();

    return results.stream()
            .map(row -> new ExpenseCarTotal(
                    (String) row[0],
                    (String) row[1],
                    (String) row[2],
                    (BigDecimal) row[3]
            ))
            .toList();
}


}
