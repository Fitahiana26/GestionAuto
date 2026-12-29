package mg.rkmadagascar.gestionautomobile.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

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

    /** Enregistre l'image et renvoie le chemin à stocker en base, ex: /uploads/payments/xxx.jpg */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le justificatif est vide");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("Le justificatif dépasse 10 Mo");
        }
        String extension = EXTENSIONS.get(file.getContentType());
        if (extension == null) {
            throw new IllegalArgumentException("Format non accepté (images, PDF, Word uniquement)");
        }

        String filename = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(ROOT);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, ROOT.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer le justificatif", e);
        }
        return "/uploads/payments/" + filename;
    }

    /** Fichier enregistré pour cette URL. Seul le nom est utilisé : impossible de sortir du dossier. */
    public Path find(String url) {
        if (url == null || !url.startsWith("/uploads/payments/")) {
            return null;
        }
        Path file = ROOT.resolve(Paths.get(url).getFileName().toString());
        return Files.isRegularFile(file) ? file : null;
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