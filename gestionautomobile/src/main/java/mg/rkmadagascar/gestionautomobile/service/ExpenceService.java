package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Expence;
import mg.rkmadagascar.gestionautomobile.entity.ExpenseCategory;
import mg.rkmadagascar.gestionautomobile.repository.ExpenceRepository;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.ExpenseCategoryRepository;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseCarTotal;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseImage;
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

    private static final int MAX_IMAGE_BASE64_LENGTH = 3_000_000; // ≈ 2 Mo

    private final ExpenceRepository repository;
    private final CarRepository carRepository;
    private final ExpenseCategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<Expence> findAll() {
        return repository.findAll();
    }

    @Transactional
    public Expence update(String id, Expence entity) {
        Expence existing = findById(id);
        entity.setId(id);

        if (entity.getImageBase64() == null || entity.getImageBase64().isBlank()) {
            // Pas de nouvelle image : on conserve l'ancienne
            entity.setImageBase64(existing.getImageBase64());
            entity.setImageType(existing.getImageType());
        } else {
            validateImage(entity.getImageBase64(), entity.getImageType());
        }

        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Expence findById(String id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(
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

        validateImage(request.imageBase64(), request.imageType());

        Expence entity = new Expence();
        entity.setAmount(request.amount());
        entity.setExpenceDate(request.expenceDate());
        entity.setDescription(request.description());
        entity.setCar(car);
        entity.setExpenseCategory(category);

        if (request.imageBase64() != null && !request.imageBase64().isBlank()) {
            entity.setImageBase64(request.imageBase64());
            entity.setImageType(request.imageType());
        }

        return repository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<Expence> findByFilters(
            String id,
            BigDecimal amount,
            LocalDate dateStart,
            LocalDate dateEnd,
            String description,
            String idCar,
            String idExpenseCategory) {
        return repository.findByFilters(
                id, amount, dateStart, dateEnd,
                description, idCar, idExpenseCategory);
    }

    @Transactional(readOnly = true)
    public List<ExpenseCarTotal> getTotalExpenseByCar() {
        List<Object[]> results = repository.getTotalExpenseByCar();

        return results.stream()
                .map(row -> new ExpenseCarTotal(
                        (String) row[0],
                        (String) row[1],
                        (String) row[2],
                        (BigDecimal) row[3]))
                .toList();
    }

    @Transactional(readOnly = true)
    public ExpenseImage getImage(String id) {
        Expence e = findById(id);
        if (e.getImageBase64() == null || e.getImageBase64().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucune image pour cette dépense");
        }
        return new ExpenseImage(e.getImageType(), e.getImageBase64());
    }

    private void validateImage(String imageBase64, String imageType) {
        if (imageBase64 == null || imageBase64.isBlank())
            return; // image facultative
        if (imageType == null || !imageType.startsWith("image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type d'image invalide");
        }
        if (imageBase64.length() > MAX_IMAGE_BASE64_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image trop lourde (max 2 Mo)");
        }
    }
}