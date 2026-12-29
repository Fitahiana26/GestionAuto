package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Statistiques du tableau de bord")
public record DashboardStats(
        @Schema(description = "Mois filtré (null si aucun)", example = "3") Integer mois,
        @Schema(description = "Année filtrée (null si aucune)", example = "2025") Integer annee,
        @Schema(description = "Nombre total de véhicules", example = "42") long totalVoitures,
        @Schema(description = "Nombre de véhicules disponibles", example = "30") long voituresDisponibles,
        @Schema(description = "Nombre de véhicules en transit", example = "5") long voituresEnTransit,
        @Schema(description = "Chiffre d'affaires de la période", example = "125000000") BigDecimal chiffreAffaires,
        @Schema(description = "Total des dépenses de la période", example = "8000000") BigDecimal depensesTotales,
        @Schema(description = "Bénéfice (chiffre d'affaires moins dépenses et prix d'achat), null si l'utilisateur n'est pas SUPER_ADMIN", example = "117000000") BigDecimal benefice,
        @Schema(description = "Nombre de ventes de la période", example = "6") long totalVentes
) {

    public DashboardStats withoutBenefice() {
        return new DashboardStats(mois, annee, totalVoitures, voituresDisponibles, voituresEnTransit,
                chiffreAffaires, depensesTotales, null, totalVentes);
    }
}
