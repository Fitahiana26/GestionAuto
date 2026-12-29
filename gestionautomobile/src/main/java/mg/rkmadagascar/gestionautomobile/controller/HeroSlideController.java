package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.HeroSlide;
import mg.rkmadagascar.gestionautomobile.service.HeroSlideService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Droits : lecture publique, écriture avec le module PARAMETRES (SecurityConfig). */
@Tag(name = "Images d'accueil", description = "Carrousel de la page d'accueil (5 images au maximum)")
@RestController
@RequestMapping("/api/hero-slides")
@RequiredArgsConstructor
public class HeroSlideController {

    private final HeroSlideService service;

    @Operation(summary = "Lister les images d'accueil", description = "Accès public.")
    @SecurityRequirements
    @GetMapping
    public List<HeroSlide> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Ajouter ou modifier une image d'accueil",
            description = "L'image est obligatoire à la création, facultative ensuite.")
    @PutMapping(value = "/{position}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public HeroSlide save(
            @PathVariable int position,
            @RequestParam(required = false) MultipartFile image,
            @RequestParam(required = false) String label,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String subtitle,
            @RequestParam(required = false) String carId) {
        return service.save(position, image, label, title, subtitle, carId);
    }

    @Operation(summary = "Supprimer une image d'accueil")
    @DeleteMapping("/{position}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int position) {
        service.delete(position);
    }
}
