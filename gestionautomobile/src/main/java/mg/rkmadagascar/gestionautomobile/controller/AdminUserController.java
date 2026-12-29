package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.ActivityPage;
import mg.rkmadagascar.gestionautomobile.dto.AdminUserRequest;
import mg.rkmadagascar.gestionautomobile.dto.AdminUserResponse;
import mg.rkmadagascar.gestionautomobile.dto.PermissionCatalog;
import mg.rkmadagascar.gestionautomobile.entity.ActivityLog;
import mg.rkmadagascar.gestionautomobile.service.ActivityLogFilter;
import mg.rkmadagascar.gestionautomobile.service.ActivityLogService;
import mg.rkmadagascar.gestionautomobile.service.AdminUserService;
import mg.rkmadagascar.gestionautomobile.service.AppModule;
import mg.rkmadagascar.gestionautomobile.service.AuthCookies;
import mg.rkmadagascar.gestionautomobile.service.JwtService;
import mg.rkmadagascar.gestionautomobile.service.PermissionService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Gestion des accès", description = "Comptes, permissions et activités (Super Administrateur uniquement)")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminUserController {

    public record PermissionsRequest(List<String> permissions) {
    }

    public record StatusRequest(boolean actif) {
    }

    public record PasswordRequest(String password) {
    }

    private final AdminUserService service;
    private final ActivityLogService activityLogService;
    private final JwtService jwtService;
    private final AuthCookies authCookies;

    @Operation(summary = "Lister les modules et les permissions possibles")
    @GetMapping("/permissions")
    public PermissionCatalog getCatalog() {
        return new PermissionCatalog(
                Arrays.stream(AppModule.values())
                        .map(module -> new PermissionCatalog.Module(module.name(), module.getLibelle(),
                                module.getActions().stream().map(Enum::name).toList()))
                        .toList(),
                PermissionService.requiredPermissions(),
                PermissionService.COMMERCIAL_REQUIRED);
    }

    @Operation(summary = "Lister tous les comptes avec leurs permissions")
    @GetMapping("/users")
    public List<AdminUserResponse> getAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un compte")
    @GetMapping("/users/{id}")
    public AdminUserResponse getById(@PathVariable String id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un compte ADMIN, COMMERCIAL ou COMPTABLE avec ses permissions")
    @PostMapping("/users")
    public ResponseEntity<AdminUserResponse> create(@RequestBody AdminUserRequest request, HttpServletRequest http) {
        AdminUserResponse created = service.create(request);
        describe(http, "Compte créé : " + created.email() + " (" + created.role() + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Modifier un compte (informations, rôle, permissions)")
    @PutMapping("/users/{id}")
    public ResponseEntity<AdminUserResponse> update(@PathVariable String id, @RequestBody AdminUserRequest request,
            @Parameter(hidden = true) Authentication authentication, HttpServletRequest http) {
        AdminUserResponse before = service.findById(id);
        AdminUserResponse after = service.update(id, request);
        describe(http, "Compte modifié : " + after.email()
                + (before.role().equals(after.role()) ? "" : ", rôle " + before.role() + " → " + after.role())
                + permissionChanges(before, after));

        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        // Le JWT porte l'email : sans nouveau cookie, changer son propre email couperait la session.
        if (authentication.getName().equals(before.email()) && !before.email().equals(after.email())) {
            response.header(HttpHeaders.SET_COOKIE,
                    authCookies.create(jwtService.generateToken(after.email())).toString());
        }
        return response.body(after);
    }

    @Operation(summary = "Remplacer les permissions d'un compte")
    @PutMapping("/users/{id}/permissions")
    public AdminUserResponse updatePermissions(@PathVariable String id, @RequestBody PermissionsRequest request,
            HttpServletRequest http) {
        AdminUserResponse before = service.findById(id);
        AdminUserResponse after = service.updatePermissions(id, request.permissions());
        describe(http, "Permissions de " + after.email() + permissionChanges(before, after));
        return after;
    }

    @Operation(summary = "Activer ou désactiver un compte",
            description = "Un compte désactivé ne peut plus se connecter et sa session en cours est refusée.")
    @PutMapping("/users/{id}/statut")
    public AdminUserResponse updateStatus(@PathVariable String id, @RequestBody StatusRequest request,
            HttpServletRequest http) {
        AdminUserResponse user = service.setActive(id, request.actif());
        describe(http, "Compte " + (user.actif() ? "activé : " : "désactivé : ") + user.email());
        return user;
    }

    @Operation(summary = "Réinitialiser le mot de passe d'un compte")
    @PutMapping("/users/{id}/mot-de-passe")
    public ResponseEntity<Void> resetPassword(@PathVariable String id, @RequestBody PasswordRequest request,
            HttpServletRequest http) {
        service.resetPassword(id, request.password());
        describe(http, "Mot de passe réinitialisé : " + service.findById(id).email());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Consulter les activités", description = "Connexions et écritures, les plus récentes d'abord.")
    @GetMapping("/activities")
    public ActivityPage getActivities(
            @RequestParam(required = false) String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Page<ActivityLog> result = activityLogService.find(userId, page, size);
        return new ActivityPage(result.getContent(), result.getNumber(), result.getTotalPages(),
                result.getTotalElements());
    }

    private static void describe(HttpServletRequest request, String detail) {
        request.setAttribute(ActivityLogFilter.DETAIL_ATTRIBUTE, detail);
    }

    private static String permissionChanges(AdminUserResponse before, AdminUserResponse after) {
        TreeSet<String> added = new TreeSet<>(after.permissions());
        before.permissions().forEach(added::remove);
        TreeSet<String> removed = new TreeSet<>(before.permissions());
        after.permissions().forEach(removed::remove);
        return (added.isEmpty() ? "" : " | ajouté : " + String.join(", ", added))
                + (removed.isEmpty() ? "" : " | retiré : " + String.join(", ", removed));
    }
}
