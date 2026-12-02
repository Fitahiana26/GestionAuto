package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.service.SaleService;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService service;

    

    @GetMapping
    public ResponseEntity<List<Sale>> getAll() {
    return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Sale> getById(@PathVariable String id) {
        Sale sale = service.findById(id);
        if (sale == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(sale);
    }


    @PutMapping("/{id}")
    public Sale update(@PathVariable String id, @RequestBody Sale entity) {
        return service.update(id, entity);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Sale> creerVente(
        @RequestParam String carId,
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dueDate) {

    Sale sale = service.creerVente(carId, dueDate);

    return ResponseEntity.status(HttpStatus.CREATED).body(sale);
    }

    @GetMapping("/paiements-en-retard")
    public ResponseEntity<List<Sale>> findPaiementsEnRetard() {
        return ResponseEntity.ok(service.findPaiementsEnRetard());
    }

}
