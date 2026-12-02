package mg.rkmadagascar.gestionautomobile.controller;

import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AdminCreateRequest;
import mg.rkmadagascar.gestionautomobile.dto.AuthResponse;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/administrators")
@RequiredArgsConstructor
public class AdminAdministratorController {

    private final AuthService authService;

    @PostMapping
    public ResponseEntity<AuthResponse.AuthUser> create(@RequestBody AdminCreateRequest request) {
        User user = authService.createAdministrator(request);
        AuthResponse.AuthUser response = new AuthResponse.AuthUser(
                user.getId(),
                user.getName(),
                user.getFirstName(),
                user.getEmail(),
                user.getContact(),
                user.getAddress(),
                new AuthResponse.RoleInfo(user.getRole().getId(), user.getRole().getLibelle())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
