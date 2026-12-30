package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import mg.rkmadagascar.gestionautomobile.dto.DashboardStats;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.ExpenceRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTests {

    @Mock
    private CarRepository carRepository;

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private ExpenceRepository expenceRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void returnsAggregatedCountsAndFinancialTotalsForSelectedMonth() {
        LocalDate startDate = LocalDate.of(2026, 2, 1);
        LocalDate endDate = LocalDate.of(2026, 2, 28);
        when(carRepository.countByDateAddedBetween(startDate, endDate)).thenReturn(12L);
        when(carRepository.countByStatus_LibelleIgnoreCaseAndDateAddedBetween(
                "Disponible", startDate, endDate)).thenReturn(5L);
        when(carRepository.countByStatus_LibelleContainingIgnoreCaseAndDateAddedBetween(
                "transit", startDate, endDate)).thenReturn(2L);
        when(saleRepository.sumSellingPricesBetween(startDate, endDate))
                .thenReturn(new BigDecimal("100000"));
        when(expenceRepository.sumAmountsBetween(startDate, endDate))
                .thenReturn(new BigDecimal("10000"));
        when(saleRepository.sumPurchasePricesForSoldCarsBetween(startDate, endDate))
                .thenReturn(new BigDecimal("70000"));
        when(saleRepository.countByDateOfSaleBetweenAndCancelledAtIsNull(startDate, endDate)).thenReturn(3L);

        DashboardStats stats = dashboardService.getStats(2, 2026);

        assertEquals(2, stats.mois());
        assertEquals(2026, stats.annee());
        assertEquals(12L, stats.totalVoitures());
        assertEquals(5L, stats.voituresDisponibles());
        assertEquals(2L, stats.voituresEnTransit());
        assertEquals(new BigDecimal("100000"), stats.chiffreAffaires());
        assertEquals(new BigDecimal("10000"), stats.depensesTotales());
        assertEquals(new BigDecimal("20000"), stats.benefice());
        assertEquals(3L, stats.totalVentes());
        verify(carRepository).countByDateAddedBetween(startDate, endDate);
        verify(saleRepository).sumPurchasePricesForSoldCarsBetween(startDate, endDate);
    }

    @Test
    void rejectsInvalidMonth() {
        ResponseStatusException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ResponseStatusException.class,
                () -> dashboardService.getStats(13, 2026));

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void returnsAllTimeStatsWhenNoPeriodIsSelected() {
        when(carRepository.count()).thenReturn(12L);
        when(carRepository.countByStatus_LibelleIgnoreCase("Disponible")).thenReturn(5L);
        when(carRepository.countByStatus_LibelleContainingIgnoreCase("transit")).thenReturn(2L);
        when(saleRepository.sumSellingPrices()).thenReturn(new BigDecimal("100000"));
        when(expenceRepository.sumAmounts()).thenReturn(new BigDecimal("10000"));
        when(saleRepository.sumPurchasePricesForSoldCars()).thenReturn(new BigDecimal("70000"));
        when(saleRepository.countByCancelledAtIsNull()).thenReturn(3L);

        DashboardStats stats = dashboardService.getStats(null, null);

        assertNull(stats.mois());
        assertNull(stats.annee());
        assertEquals(12L, stats.totalVoitures());
        assertEquals(new BigDecimal("20000"), stats.benefice());
    }

    @Test
    void rejectsPeriodWhenOnlyMonthOrYearIsProvided() {
        ResponseStatusException exception = org.junit.jupiter.api.Assertions.assertThrows(
                ResponseStatusException.class,
                () -> dashboardService.getStats(6, null));

        assertEquals(400, exception.getStatusCode().value());
    }
}
