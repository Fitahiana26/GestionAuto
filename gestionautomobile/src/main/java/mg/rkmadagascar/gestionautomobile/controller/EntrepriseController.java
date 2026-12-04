package mg.rkmadagascar.gestionautomobile.controller;

import jakarta.validation.Valid;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.EntrepriseRequest;
import mg.rkmadagascar.gestionautomobile.entity.Entreprise;
import mg.rkmadagascar.gestionautomobile.service.EntrepriseService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/entreprise")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EntrepriseController {

    private final EntrepriseService service;

    @GetMapping
    public ResponseEntity<Entreprise> get() {
        Optional<Entreprise> entreprise = service.find();
        return entreprise.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    public ResponseEntity<Entreprise> save(@Valid @RequestBody EntrepriseRequest request) {
        return ResponseEntity.ok(service.save(request));
    }
}
