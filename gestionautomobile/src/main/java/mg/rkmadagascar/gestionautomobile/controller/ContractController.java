package mg.rkmadagascar.gestionautomobile.controller;

import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DocumentSummary;
import mg.rkmadagascar.gestionautomobile.service.ContractService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contracts")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('DOCUMENTS_CREER')")
public class ContractController {

    private final ContractService service;

    @PostMapping("/generate/{saleId}")
    public ResponseEntity<DocumentSummary> generate(@PathVariable String saleId) {
        return ResponseEntity.ok(service.generateForSale(saleId));
    }
}
