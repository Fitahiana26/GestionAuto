package mg.rkmadagascar.gestionautomobile.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.HeroSlide;
import mg.rkmadagascar.gestionautomobile.repository.HeroSlideRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Les 5 images du carrousel de la page d'accueil. */
@Service
@RequiredArgsConstructor
public class HeroSlideService {

    private static final int MAX_SLIDES = 5;

    private final HeroSlideRepository repository;
    private final CarMediaStorageService storage;

    public List<HeroSlide> findAll() {
        return repository.findAll(Sort.by("position"));
    }

    /** Crée ou modifie une place. Sans nouvelle image, l'image actuelle est gardée. */
    public HeroSlide save(int position, MultipartFile image, String label, String title, String subtitle,
            String carId) {
        if (position < 1 || position > MAX_SLIDES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La position doit être comprise entre 1 et " + MAX_SLIDES + ".");
        }
        HeroSlide slide = repository.findById(position).orElseGet(HeroSlide::new);
        String oldUrl = slide.getImageUrl();
        boolean newImage = image != null && !image.isEmpty();
        if (!newImage && oldUrl == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez une image.");
        }
        slide.setPosition(position);
        slide.setLabel(clean(label, 40, "Le nom de l'onglet"));
        slide.setTitle(clean(title, 120, "Le titre"));
        slide.setSubtitle(clean(subtitle, 160, "Le sous-titre"));
        slide.setCarId(clean(carId, 50, "La voiture"));
        if (!newImage) {
            return repository.saveAndFlush(slide);
        }

        String newUrl = storage.store(image);
        slide.setImageUrl(newUrl);
        HeroSlide saved;
        try {
            saved = repository.saveAndFlush(slide);
        } catch (RuntimeException e) {
            storage.deleteByUrl(newUrl);
            throw e;
        }
        // L'ancien fichier n'est supprimé qu'une fois le nouveau enregistré en base.
        storage.deleteByUrl(oldUrl);
        return saved;
    }

    public void delete(int position) {
        HeroSlide slide = repository.findById(position).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image d'accueil introuvable."));
        repository.delete(slide);
        storage.deleteByUrl(slide.getImageUrl());
    }

    private static String clean(String value, int max, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        if (text.length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    field + " ne doit pas dépasser " + max + " caractères.");
        }
        return text;
    }
}
