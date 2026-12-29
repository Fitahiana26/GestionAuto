package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Schema(description = "Modules, actions possibles et dépendances entre permissions")
public record PermissionCatalog(
        List<Module> modules,
        @Schema(description = "Permission → permissions ajoutées automatiquement avec elle") Map<String, Set<String>> required,
        @Schema(description = "Permissions obligatoires d'un compte COMMERCIAL") Set<String> commercialRequired) {

    public record Module(String code, String libelle, List<String> actions) {
    }
}
