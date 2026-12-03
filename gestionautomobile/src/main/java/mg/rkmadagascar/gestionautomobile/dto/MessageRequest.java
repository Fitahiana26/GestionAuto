package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Contenu d'un message à envoyer")
public class MessageRequest {
    @Schema(description = "Texte du message", example = "Bonjour, cette voiture est-elle toujours disponible ?")
    private String message;
}