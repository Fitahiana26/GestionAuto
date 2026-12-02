package mg.rkmadagascar.gestionautomobile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentUploadRequest {

    @NotBlank
    @Size(max = 255)
    private String name;

    @Size(max = 100)
    private String contentType;

    @NotBlank
    @Size(max = 20_971_520)
    private String contentBase64;
}
