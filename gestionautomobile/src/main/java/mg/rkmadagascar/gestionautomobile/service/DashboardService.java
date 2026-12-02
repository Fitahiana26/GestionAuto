package mg.rkmadagascar.gestionautomobile.service;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DashboardStats;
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
                saleRepository.countByDateOfSaleBetween(startDate, endDate)
        );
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
                saleRepository.count()
        );
    }
}
