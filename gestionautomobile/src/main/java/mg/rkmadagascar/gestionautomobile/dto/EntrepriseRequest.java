package mg.rkmadagascar.gestionautomobile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EntrepriseRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String nif,
        @Size(max = 50) String stat,
        @Size(max = 3_000_000)
        @Pattern(regexp = "^data:image/(png|jpeg|webp|gif);base64,[A-Za-z0-9+/]+={0,2}$")
        String logo,
        @Size(max = 255) String address) {
}
