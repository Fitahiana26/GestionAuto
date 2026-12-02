package mg.rkmadagascar.gestionautomobile.controller;

import java.security.Principal;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.CarImportResult;
import mg.rkmadagascar.gestionautomobile.service.CarImportService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarImportController {

    private final CarImportService carImportService;

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CarImportResult importCars(
            @RequestPart("file") MultipartFile file,
            Principal principal) {
        return carImportService.importCars(file, principal.getName());
    }
}
