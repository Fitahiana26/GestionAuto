package mg.rkmadagascar.gestionautomobile.controller;

import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.DashboardStats;
import mg.rkmadagascar.gestionautomobile.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    public DashboardStats getStats(
            @RequestParam(value = "month", required = false) Integer month,
            @RequestParam(value = "year", required = false) Integer year) {
        return dashboardService.getStats(month, year);
    }
}
