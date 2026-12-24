package mg.rkmadagascar.gestionautomobile.service;

import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.CarMedia;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Rattache les images d'une archive ZIP aux voitures qui viennent d'être
 * importées.
 *
 * Nom attendu des fichiers : NUMERO_DE_CHASSIS.jpg ou NUMERO_DE_CHASSIS-2.png
 * (le chiffre donne l'ordre).
 */
@Service
@RequiredArgsConstructor
public class CarImportPhotoService {

    private static final long MAX_ZIP_SIZE = 100L * 1024 * 1024;
    private static final int MAX_ENTRIES = 1000;
    private static final long MAX_TOTAL_BYTES = 200L * 1024 * 1024;
    //public static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024; // 20 Mo par image
    private static final int MAX_PHOTOS_PER_CAR = 10;

    private static final Pattern IMAGE_NAME = Pattern.compile("^(.+)\\.(jpe?g|jfif|png|gif|webp)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern INDEXED = Pattern.compile("^(.+)[-_](\\d{1,3})$");

    private final CarMediaStorageService storage;
    private final CarMediaService mediaService;

    public record PhotoImportResult(int imported, List<String> warnings) {
    }

    private record Stored(Car car, int order, String url) {
    }

    /**
     * À appeler avant d'enregistrer les voitures : refuse tout de suite une archive
     * invalide.
     */
    public void validate(MultipartFile zip) {
        if (zip == null || zip.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'archive d'images est vide.");
        }
        String name = zip.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Les images doivent être envoyées dans un fichier .zip.");
        }
        if (zip.getSize() > MAX_ZIP_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L'archive d'images ne doit pas dépasser 100 Mo.");
        }
    }

    public PhotoImportResult attach(MultipartFile zip, List<Car> savedCars) {
        Map<String, Car> carsByChassis = new HashMap<>();
        for (Car car : savedCars) {
            String key = normalize(car.getChassisNumber());
            if (!key.isEmpty())
                carsByChassis.putIfAbsent(key, car);
        }

        List<String> warnings = new ArrayList<>();
        List<Stored> stored = new ArrayList<>();
        Map<String, Integer> countPerCar = new HashMap<>();
        int entries = 0;
        long total = 0;

        try (ZipInputStream in = new ZipInputStream(zip.getInputStream())) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                if (entry.isDirectory())
                    continue;

                String path = entry.getName();
                String fileName = baseName(path);
                if (path.startsWith("__MACOSX") || fileName.startsWith("."))
                    continue;

                if (++entries > MAX_ENTRIES) {
                    warnings.add("Archive trop volumineuse : seules les " + MAX_ENTRIES
                            + " premières entrées ont été lues.");
                    break;
                }

                Matcher imageMatcher = IMAGE_NAME.matcher(fileName);
                if (!imageMatcher.matches()) {
                    warnings.add("Fichier ignoré (ce n'est pas une image reconnue) : " + fileName);
                    continue;
                }

                // 1) le nom complet est un numéro de châssis ; 2) sinon "CHASSIS-2" -> châssis
                // + ordre.
                String base = imageMatcher.group(1);
                int order = 1;
                Car car = carsByChassis.get(normalize(base));
                if (car == null) {
                    Matcher indexed = INDEXED.matcher(base);
                    if (indexed.matches()) {
                        car = carsByChassis.get(normalize(indexed.group(1)));
                        order = Integer.parseInt(indexed.group(2));
                    }
                }
                if (car == null) {
                    warnings.add("Aucune voiture importée ne correspond à l'image : " + fileName);
                    continue;
                }
                if (countPerCar.getOrDefault(car.getId(), 0) >= MAX_PHOTOS_PER_CAR) {
                    warnings.add("Maximum " + MAX_PHOTOS_PER_CAR + " photos par voiture : " + fileName + " ignorée.");
                    continue;
                }

                // On lit au plus 5 Mo + 1 octet : une entrée plus grosse est refusée sans être
                // chargée en entier.
                byte[] data = in.readNBytes((int) CarMediaStorageService.MAX_IMAGE_BYTES + 1);
                total += data.length;
                if (total > MAX_TOTAL_BYTES) {
                    warnings.add("Archive trop volumineuse : la lecture s'est arrêtée à " + fileName + ".");
                    break;
                }

                try {
                    String url = storage.store(data, fileName);
                    stored.add(new Stored(car, order, url));
                    countPerCar.merge(car.getId(), 1, Integer::sum);
                } catch (ResponseStatusException e) {
                    warnings.add(e.getReason());
                }
            }
        } catch (IOException e) {
            stored.forEach(item -> storage.deleteByUrl(item.url()));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire l'archive ZIP.");
        }

        // Les lignes car_media sont créées dans l'ordre des numéros (-1, -2, -3...).
        stored.sort(Comparator.comparing((Stored item) -> item.car().getId()).thenComparingInt(Stored::order));
        try {
            for (Stored item : stored) {
                CarMedia media = new CarMedia();
                media.setUrl(item.url());
                media.setCar(item.car());
                mediaService.create(media);
            }
        } catch (RuntimeException e) {
            // Aucun fichier orphelin si l'enregistrement échoue.
            stored.forEach(item -> storage.deleteByUrl(item.url()));
            throw e;
        }

        return new PhotoImportResult(stored.size(), List.copyOf(warnings));
    }

    /**
     * Nom du fichier sans dossier : le chemin de l'archive n'est jamais utilisé
     * pour écrire sur le disque.
     */
    private static String baseName(String path) {
        String normalized = path.replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }
}