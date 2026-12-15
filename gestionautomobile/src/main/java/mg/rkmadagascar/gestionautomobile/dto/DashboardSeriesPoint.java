package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;

public record DashboardSeriesPoint(
        String periode, // "2026-12" ou "2026-12-15"
        long nombreVentes,
        BigDecimal chiffreAffaires,
        BigDecimal depenses) {
}