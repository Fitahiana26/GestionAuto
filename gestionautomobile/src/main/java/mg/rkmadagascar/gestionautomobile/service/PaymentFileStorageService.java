package mg.rkmadagascar.gestionautomobile.service;

import mg.rkmadagascar.gestionautomobile.dto.Justificatif;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class PaymentFileStorageService {

    private static final Path ROOT = Paths.get("uploads", "payments");
    private static final long MAX_SIZE = 10L * 1024 * 1024; // 10 Mo

    // On déduit l'extension du type MIME, pas du nom envoyé par le client
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
                    "application/pdf", ".pdf",
        "application/msword", ".doc",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", ".docx"
    );

    /** Vérifie le justificatif envoyé ; null s'il n'y en a pas. Il est ensuite enregistré en base. */
    public Justificatif validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le justificatif dépasse 10 Mo");
        }
        String type = file.getContentType();
        if (type == null || !EXTENSIONS.containsKey(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Format non accepté (images, PDF, Word uniquement)");
        }
        try {
            return new Justificatif("justificatif" + extension(type), type, file.getBytes());
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire le justificatif", e);
        }
    }

    static String extension(String contentType) {
        return EXTENSIONS.getOrDefault(contentType, "");
    }

    /** Fichier d'un ancien paiement. Seul le nom est utilisé : impossible de sortir du dossier. */
    public Optional<Justificatif> read(String url) {
        if (url == null || !url.startsWith("/uploads/payments/")) {
            return Optional.empty();
        }
        Path file = ROOT.resolve(Paths.get(url).getFileName().toString());
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        String name = file.getFileName().toString();
        String type = EXTENSIONS.entrySet().stream()
                .filter(entry -> name.toLowerCase(Locale.ROOT).endsWith(entry.getValue()))
                .map(Map.Entry::getKey).findFirst().orElse("application/octet-stream");
        try {
            return Optional.of(new Justificatif(name, type, Files.readAllBytes(file)));
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire le justificatif", e);
        }
    }

    /** Supprime un fichier (utile si le paiement est annulé ou l'image remplacée) */
    public void delete(String url) {
        if (url == null || !url.startsWith("/uploads/payments/")) {
            return;
        }
        try {
            Files.deleteIfExists(ROOT.resolve(Paths.get(url).getFileName().toString()));
        } catch (IOException ignored) {
        }
    }
}