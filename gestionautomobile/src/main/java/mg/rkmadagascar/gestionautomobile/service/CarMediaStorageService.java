package mg.rkmadagascar.gestionautomobile.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

/**
 * Enregistre les photos des voitures dans le dossier {app.upload-dir}/cars
 * et retourne l'URL publique correspondante (ex. /uploads/cars/ab12....jpg).
 */
@Service
public class CarMediaStorageService {

    private static final String URL_PREFIX = "/uploads/cars/";

    /**
     * Taille maximale d'une image (vérifiée ici, car la limite Spring est plus
     * large pour les imports).
     */
    public static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;

    /**
     * Formats autorisés : type réel du fichier -> extension utilisée pour le nom.
     */
    private static final Map<String, String> EXTENSIONS = Map.of(
            "jpg", "jpg",
            "png", "png",
            "gif", "gif",
            "webp", "webp");

    private final Path carsDirectory;

    public CarMediaStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.carsDirectory = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("cars");
    }

    /**
     * Vérifie le fichier envoyé, l'enregistre sous un nom aléatoire et retourne son
     * URL publique.
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vide.");
        }
        try {
            return store(file.getBytes(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier.");
        }
    }

    /**
     * Vérifie le contenu d'une image (taille et vrai format), l'enregistre et
     * retourne son URL publique.
     */
    public String store(byte[] content, String originalName) {
        String label = originalName == null ? "fichier" : originalName;

        if (content == null || content.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vide : " + label + ".");
        }
        if (content.length > MAX_IMAGE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Image trop lourde (5 Mo maximum) : " + label + ".");
        }

        String type = detectType(content);
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Format non autorisé : " + label + ". Formats acceptés : JPG, PNG, GIF, WEBP.");
        }

        // Nom aléatoire : on ne réutilise jamais le nom envoyé par l'utilisateur.
        String fileName = UUID.randomUUID() + "." + EXTENSIONS.get(type);

        try {
            Files.createDirectories(carsDirectory);
            Files.write(carsDirectory.resolve(fileName), content);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Impossible d'enregistrer l'image.");
        }

        return URL_PREFIX + fileName;
    }

    /**
     * Supprime le fichier correspondant à une URL /uploads/cars/xxx. Sans effet si
     * le fichier n'existe pas.
     */
    public void deleteByUrl(String url) {
        if (url == null || !url.startsWith(URL_PREFIX))
            return;

        String fileName = url.substring(URL_PREFIX.length());
        Path target = carsDirectory.resolve(fileName).normalize();

        // Sécurité : on ne supprime jamais en dehors du dossier des photos.
        if (!target.startsWith(carsDirectory))
            return;

        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Le fichier reste sur le disque, mais la ligne de base peut quand même être
            // supprimée.
        }
    }

    /**
     * Détecte le vrai type de l'image en lisant les premiers octets du contenu
     * (et non son nom ou le type annoncé, qui peuvent être faux).
     */
    private String detectType(byte[] data) {
        if (data.length < 12)
            return null;

        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "jpg"; // couvre aussi les fichiers .jpeg et .jfif
        }
        if ((data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return "png";
        }
        String start = new String(data, 0, 4, StandardCharsets.US_ASCII);
        if (start.equals("GIF8")) {
            return "gif";
        }
        String webp = new String(data, 8, 4, StandardCharsets.US_ASCII);
        if (start.equals("RIFF") && webp.equals("WEBP")) {
            return "webp";
        }
        return null;
    }
}