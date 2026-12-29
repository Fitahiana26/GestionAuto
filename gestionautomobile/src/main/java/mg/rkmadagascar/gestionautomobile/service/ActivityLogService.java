package mg.rkmadagascar.gestionautomobile.service;

import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.ActivityLog;
import mg.rkmadagascar.gestionautomobile.repository.ActivityLogRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private static final Logger LOG = LoggerFactory.getLogger(ActivityLogService.class);
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_DETAIL_LENGTH = 255;

    private final ActivityLogRepository repository;
    private final UserRepository userRepository;

    public Page<ActivityLog> find(String userId, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "dateAction"));
        return userId == null || userId.isBlank()
                ? repository.findAll(request)
                : repository.findByUserId(userId, request);
    }

    /** L'échec d'une trace ne doit jamais faire échouer l'action de l'utilisateur. */
    public void record(String userId, String email, String role, String module, String action,
            String detail, int status) {
        try {
            ActivityLog entry = new ActivityLog();
            entry.setUserId(userId);
            entry.setUserEmail(email);
            entry.setUserRole(role);
            entry.setModule(module);
            entry.setAction(action);
            entry.setDetail(detail == null || detail.length() <= MAX_DETAIL_LENGTH
                    ? detail : detail.substring(0, MAX_DETAIL_LENGTH));
            entry.setStatut(status);
            repository.save(entry);
        } catch (RuntimeException exception) {
            LOG.error("Activité non enregistrée pour {} : {} {}", email, action, module, exception);
        }
    }

    public String findUserId(String email) {
        return userRepository.findByEmail(email).map(user -> user.getId()).orElse(null);
    }
}
