package mg.rkmadagascar.gestionautomobile.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.EntrepriseRequest;
import mg.rkmadagascar.gestionautomobile.entity.Entreprise;
import mg.rkmadagascar.gestionautomobile.repository.EntrepriseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EntrepriseService {

    public static final String ENTREPRISE_ID = "ENT001";

    private final EntrepriseRepository repository;

    @Transactional(readOnly = true)
    public Optional<Entreprise> find() {
        return repository.findById(ENTREPRISE_ID);
    }

    @Transactional
    public Entreprise save(EntrepriseRequest request) {
        Entreprise entreprise = repository.findById(ENTREPRISE_ID).orElseGet(Entreprise::new);
        entreprise.setId(ENTREPRISE_ID);
        entreprise.setName(request.name().trim());
        entreprise.setNif(normalize(request.nif()));
        entreprise.setStat(normalize(request.stat()));
        entreprise.setLogo(request.logo());
        entreprise.setAddress(normalize(request.address()));
        return repository.save(entreprise);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
