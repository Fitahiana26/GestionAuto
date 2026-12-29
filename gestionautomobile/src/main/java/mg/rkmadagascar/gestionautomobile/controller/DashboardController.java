package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DashboardSeriesPoint;
import mg.rkmadagascar.gestionautomobile.dto.DashboardStats;
import mg.rkmadagascar.gestionautomobile.service.DashboardService;
import mg.rkmadagascar.gestionautomobile.service.SecurityUtils;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Tableau de bord", description = "Statistiques globales de l'activité (administrateurs)")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

        private final DashboardService dashboardService;

        @Operation(summary = "Statistiques du tableau de bord", description = "Retourne le nombre de véhicules, le chiffre d'affaires, les dépenses, le bénéfice et le nombre de ventes sur une période. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Statistiques calculées"),
                        @ApiResponse(responseCode = "400", description = "Période invalide", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping("/stats")
        public DashboardStats getStats(
                        @Parameter(description = "Date de début (incluse)", example = "2026-01-01") @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @Parameter(description = "Date de fin (incluse)", example = "2026-12-31") @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
                validateRange(from, to);
                DashboardStats stats = dashboardService.getStatsForRange(from, to);
                // Bénéfice = CA − dépenses − prix d'achat : l'afficher révélerait le prix d'achat.
                return SecurityUtils.isSuperAdmin() ? stats : stats.withoutBenefice();
        }

        @Operation(summary = "Évolution des ventes, recettes et dépenses", description = "Retourne une série regroupée par jour ou par mois pour alimenter les graphiques.")
        @GetMapping("/series")
        public List<DashboardSeriesPoint> getSeries(
                        @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        @Parameter(description = "Regroupement : jour ou mois", example = "mois") @RequestParam(value = "groupBy", defaultValue = "mois") String groupBy) {
                validateRange(from, to);
                if (!groupBy.equals("jour") && !groupBy.equals("mois")) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                        "groupBy doit valoir 'jour' ou 'mois'");
                }
                return dashboardService.getSeries(from, to, groupBy);
        }

        private void validateRange(LocalDate from, LocalDate to) {
                if (from.isAfter(to)) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                        "La date de début doit précéder la date de fin");
                }
        }
}