package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.dto.ExpenseCarTotal;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseRequest;
import mg.rkmadagascar.gestionautomobile.entity.Expence;
import mg.rkmadagascar.gestionautomobile.service.ExpenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/expences")
@RequiredArgsConstructor
public class ExpenceController {

    private final ExpenceService service;

    
@GetMapping
public List<Expence> findByFilters(
        @RequestParam(required = false) String id,
        @RequestParam(required = false) BigDecimal amount,
        @RequestParam(required = false) LocalDate dateStart,
        @RequestParam(required = false) LocalDate dateEnd,
        @RequestParam(required = false) String description,
        @RequestParam(required = false) String noticed,
        @RequestParam(required = false) String idCar,
        @RequestParam(required = false) String idExpenseCategory
) {
    return service.findByFilters(
            id, amount, dateStart, dateEnd,
            description, noticed, idCar, idExpenseCategory
    );
}


    @GetMapping("/{id}")
    public Expence getById(@PathVariable String id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public Expence update(@PathVariable String id, @RequestBody Expence entity) {
        return service.update(id, entity);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Expence create(@RequestBody ExpenseRequest request) {
        return service.create(request);
    }

    //cout total d'un depense par voiture
    @GetMapping("/total-by-car")
public List<ExpenseCarTotal> getTotalExpenseByCar() {
    return service.getTotalExpenseByCar();
}
}
