
package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Total des dépenses d'un véhicule")
public record ExpenseCarTotal(
    @Schema(description = "Identifiant du véhicule") String idCar,
    @Schema(description = "Nom du véhicule", example = "Toyota Corolla") String nameCar,
    @Schema(description = "Catégories de dépenses concernées") String categories,
    @Schema(description = "Coût total des dépenses", example = "450000") BigDecimal totalExpense
) {}
