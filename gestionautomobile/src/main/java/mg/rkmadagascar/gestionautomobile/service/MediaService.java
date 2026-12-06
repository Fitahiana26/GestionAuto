package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.entity.Media;
import mg.rkmadagascar.gestionautomobile.dto.VideoMediaRequest;
import mg.rkmadagascar.gestionautomobile.repository.MediaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Locale;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MediaService {

    private final MediaRepository repository;

    @Transactional(readOnly = true)
    public List<Media> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Media findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Media introuvable : " + id));
    }

    @Transactional
    public Media create(Media entity) {
        entity.setId(null);
        if (entity.getDate() == null) {
            entity.setDate(LocalDate.now());
        }
        return repository.save(entity);
    }

    @Transactional
    public Media createVideo(VideoMediaRequest request) {
        String url = request.url().trim();
        if (!isFacebookUrl(url)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "L'URL doit être une adresse HTTPS Facebook ou fb.watch valide");
        }

        Media media = new Media();
        media.setUrl(Base64.getEncoder().encodeToString(url.getBytes(StandardCharsets.UTF_8)));
        media.setDate(LocalDate.now());
        media.setDescription(request.description().trim());
        return repository.save(media);
    }

    @Transactional
    public Media update(String id, Media entity) {
        findById(id);
        entity.setId(id);
        return repository.save(entity);
    }

    @Transactional
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    private boolean isFacebookUrl(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null) {
                return false;
            }

            String normalizedHost = host.toLowerCase(Locale.ROOT);
            return normalizedHost.equals("facebook.com")
                    || normalizedHost.endsWith(".facebook.com")
                    || normalizedHost.equals("fb.watch");
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
