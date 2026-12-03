package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DashboardStats;
import mg.rkmadagascar.gestionautomobile.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tableau de bord", description = "Statistiques globales de l'activité (administrateurs)")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Statistiques du tableau de bord",
            description = "Retourne le nombre de véhicules, le chiffre d'affaires, les dépenses, le bénéfice et le nombre de ventes, éventuellement filtrés par mois et année. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statistiques calculées"),
            @ApiResponse(responseCode = "400", description = "Mois ou année invalide", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/stats")
    public DashboardStats getStats(
            @Parameter(description = "Mois (1 à 12). Sans valeur, aucun filtre sur le mois", example = "3") @RequestParam(value = "month", required = false) Integer month,
            @Parameter(description = "Année. Sans valeur, aucun filtre sur l'année", example = "2025") @RequestParam(value = "year", required = false) Integer year) {
        return dashboardService.getStats(month, year);
    }
}
