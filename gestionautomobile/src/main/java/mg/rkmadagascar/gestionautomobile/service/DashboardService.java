package mg.rkmadagascar.gestionautomobile.service;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DashboardSeriesPoint;
import mg.rkmadagascar.gestionautomobile.dto.DashboardStats;
import mg.rkmadagascar.gestionautomobile.entity.Expence;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.ExpenceRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final CarRepository carRepository;
    private final SaleRepository saleRepository;
    private final ExpenceRepository expenceRepository;

    @Transactional(readOnly = true)
    public DashboardStats getStats(Integer month, Integer year) {
        if (month == null && year == null) {
            return getAllTimeStats();
        }
        if (month == null || year == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le mois et l’année doivent être fournis ensemble");
        }

        YearMonth period;
        try {
            period = YearMonth.of(year, month);
        } catch (DateTimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mois ou année invalide");
        }

        LocalDate startDate = period.atDay(1);
        LocalDate endDate = period.atEndOfMonth();
        return getStatsForRange(startDate, endDate, month, year);
    }

    @Transactional(readOnly = true)
    public DashboardStats getStatsForRange(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return getAllTimeStats();
        }
        if (from == null || to == null || from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de début et la date de fin doivent être fournies dans le bon ordre");
        }
        return getStatsForRange(from, to, null, null);
    }

    private DashboardStats getStatsForRange(
            LocalDate startDate,
            LocalDate endDate,
            Integer month,
            Integer year) {
        long totalVoitures = carRepository.countByDateAddedBetween(startDate, endDate);
        long voituresDisponibles = carRepository.countByStatus_LibelleIgnoreCaseAndDateAddedBetween(
                "Disponible", startDate, endDate);
        long voituresEnTransit = carRepository.countByStatus_LibelleContainingIgnoreCaseAndDateAddedBetween(
                "transit", startDate, endDate);
        BigDecimal chiffreAffaires = saleRepository.sumSellingPricesBetween(startDate, endDate);
        BigDecimal depensesTotales = expenceRepository.sumAmountsBetween(startDate, endDate);
        BigDecimal prixAchatVoituresVendues =
                saleRepository.sumPurchasePricesForSoldCarsBetween(startDate, endDate);
        BigDecimal benefice = chiffreAffaires
                .subtract(depensesTotales)
                .subtract(prixAchatVoituresVendues);

        return new DashboardStats(
                month,
                year,
                totalVoitures,
                voituresDisponibles,
                voituresEnTransit,
                chiffreAffaires,
                depensesTotales,
                benefice,
                saleRepository.countByDateOfSaleBetweenAndCancelledAtIsNull(startDate, endDate));
    }

    private DashboardStats getAllTimeStats() {
        BigDecimal chiffreAffaires = saleRepository.sumSellingPrices();
        BigDecimal depensesTotales = expenceRepository.sumAmounts();
        BigDecimal prixAchatVoituresVendues = saleRepository.sumPurchasePricesForSoldCars();
        BigDecimal benefice = chiffreAffaires
                .subtract(depensesTotales)
                .subtract(prixAchatVoituresVendues);

        return new DashboardStats(
                null,
                null,
                carRepository.count(),
                carRepository.countByStatus_LibelleIgnoreCase("Disponible"),
                carRepository.countByStatus_LibelleContainingIgnoreCase("transit"),
                chiffreAffaires,
                depensesTotales,
                benefice,
                saleRepository.countByCancelledAtIsNull());
    }

    @Transactional(readOnly = true)
    public List<DashboardSeriesPoint> getSeries(
            LocalDate from,
            LocalDate to,
            String groupBy) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de début et la date de fin doivent être fournies dans le bon ordre");
        }
        if (!"jour".equals(groupBy) && !"mois".equals(groupBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "groupBy doit valoir 'jour' ou 'mois'");
        }

        Map<String, SeriesAccumulator> series = new TreeMap<>();
        for (Sale sale : saleRepository.findAll()) {
            LocalDate date = sale.getDateOfSale();
            if (date == null || date.isBefore(from) || date.isAfter(to)) {
                continue;
            }
            SeriesAccumulator accumulator = series.computeIfAbsent(periodKey(date, groupBy),
                    ignored -> new SeriesAccumulator());
            BigDecimal amount = sale.getSellingPrice() == null ? BigDecimal.ZERO : sale.getSellingPrice();
            if (sale.getCancelledAt() == null) {
                accumulator.nombreVentes++;
            } else if (sale.getRemainingAmount() != null) {
                // Vente annulée : seul l'acompte conservé compte.
                amount = amount.subtract(sale.getRemainingAmount());
            }
            accumulator.chiffreAffaires = accumulator.chiffreAffaires.add(amount);
        }

        for (Expence expence : expenceRepository.findAll()) {
            LocalDate date = expence.getExpenceDate();
            if (date == null || date.isBefore(from) || date.isAfter(to)) {
                continue;
            }
            SeriesAccumulator accumulator = series.computeIfAbsent(periodKey(date, groupBy),
                    ignored -> new SeriesAccumulator());
            accumulator.depenses = accumulator.depenses.add(
                    expence.getAmount() == null ? BigDecimal.ZERO : expence.getAmount());
        }

        return series.entrySet().stream()
                .map(entry -> new DashboardSeriesPoint(
                        entry.getKey(),
                        entry.getValue().nombreVentes,
                        entry.getValue().chiffreAffaires,
                        entry.getValue().depenses))
                .toList();
    }

    private static String periodKey(LocalDate date, String groupBy) {
        return "jour".equals(groupBy)
                ? date.toString()
                : YearMonth.from(date).toString();
    }

    private static final class SeriesAccumulator {
        private long nombreVentes;
        private BigDecimal chiffreAffaires = BigDecimal.ZERO;
        private BigDecimal depenses = BigDecimal.ZERO;
    }
}
