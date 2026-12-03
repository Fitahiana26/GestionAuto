package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Administration", description = "Gestion des comptes administrateurs (rôle ADMIN)")
@RestController
@RequestMapping("/api/admin/administrators")
@RequiredArgsConstructor
public class AdminAdministratorController {

    private final AuthService authService;

    @Operation(summary = "Créer un administrateur",
            description = "Crée un nouveau compte avec le rôle ADMIN. Nom, email et mot de passe sont obligatoires. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Administrateur créé"),
            @ApiResponse(responseCode = "400", description = "Nom, email ou mot de passe manquant", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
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
