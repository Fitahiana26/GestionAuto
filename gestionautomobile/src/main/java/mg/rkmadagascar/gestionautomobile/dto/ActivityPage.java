package mg.rkmadagascar.gestionautomobile.dto;

import java.util.List;
import mg.rkmadagascar.gestionautomobile.entity.ActivityLog;

public record ActivityPage(List<ActivityLog> items, int page, int totalPages, long total) {
}
