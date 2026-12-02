package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.dto.PaymentDetailDTO;
import mg.rkmadagascar.gestionautomobile.dto.PaymentRequest;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService service;

    @GetMapping
    public List<Payment> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Payment getById(@PathVariable String id) {
        return service.findById(id);
    }


    @PutMapping("/{id}")
    public Payment update(@PathVariable String id, @RequestBody Payment entity) {
        return service.update(id, entity);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

     @PostMapping
    public ResponseEntity<Payment> enregistrerPaiement(
            @RequestBody PaymentRequest request) {

        Payment payment =
                service.enregistrerPaiement(request);

        return ResponseEntity.ok(payment);
    }

    @GetMapping("lister")
    public ResponseEntity<List<Payment>> listerPaiements() {
        return ResponseEntity.ok(service.listerPaiements());
    }

    @GetMapping("/vente/{saleId}")
    public ResponseEntity<PaymentDetailDTO> getDetailPaiementVente(
    @PathVariable String saleId) {

            return ResponseEntity.ok(
            service.getDetailPaiementVente(saleId)
    );
    }
}
