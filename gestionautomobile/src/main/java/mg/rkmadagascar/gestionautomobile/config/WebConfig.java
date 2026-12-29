package mg.rkmadagascar.gestionautomobile.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String uploadDir;

    public WebConfig(@Value("${app.upload-dir}") String uploadDir) {
        this.uploadDir = uploadDir;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        // Seules les photos de voitures sont publiques. Les justificatifs de paiement passent par
        // GET /api/payments/{id}/justificatif, qui vérifie les droits.
        // toUri() ajoute le "/" final et gère correctement les chemins Windows.
        registry.addResourceHandler("/uploads/cars/**")
                .addResourceLocations(withTrailingSlash(root.resolve("cars").toUri().toString()));
    }

    private static String withTrailingSlash(String location) {
        return location.endsWith("/") ? location : location + "/";
    }
}