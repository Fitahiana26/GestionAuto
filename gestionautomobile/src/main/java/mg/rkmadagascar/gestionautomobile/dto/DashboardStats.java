package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;

public record DashboardStats(
        Integer mois,
        Integer annee,
        long totalVoitures,
        long voituresDisponibles,
        long voituresEnTransit,
        BigDecimal chiffreAffaires,
        BigDecimal depensesTotales,
        BigDecimal benefice,
        long totalVentes
) {
}
