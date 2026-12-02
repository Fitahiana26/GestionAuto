package mg.rkmadagascar.gestionautomobile.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AuthResponse;
import mg.rkmadagascar.gestionautomobile.dto.LoginRequest;
import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.service.AuthCookies;
import mg.rkmadagascar.gestionautomobile.service.AuthService;
import mg.rkmadagascar.gestionautomobile.service.JwtService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;
    private final JwtService jwtService;
    private final AuthCookies authCookies;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest req, HttpServletRequest request) {
        return withSessionCookie(HttpStatus.CREATED, service.register(req, request.getRemoteAddr()));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest req, HttpServletRequest request) {
        return withSessionCookie(HttpStatus.OK, service.login(req, request.getRemoteAddr()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookies.clear().toString())
                .build();
    }

    /**
     * Le JWT est posé dans un cookie HttpOnly pour le frontend. Il reste aussi dans
     * le corps de la réponse pour les clients d'API (Postman, tests) qui utilisent
     * l'en-tête Authorization.
     */
    private ResponseEntity<AuthResponse> withSessionCookie(HttpStatus status, User user) {
        AuthResponse response = jwtService.createAuthResponse(user);
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, authCookies.create(response.accessToken()).toString())
                .body(response);
    }

    @GetMapping("/me")
    public AuthResponse.AuthUser getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        User user = service.getCurrentUser(userDetails.getUsername());
        return new AuthResponse.AuthUser(
                user.getId(),
                user.getName(),
                user.getFirstName(),
                user.getEmail(),
                user.getContact(),
                user.getAddress(),
                new AuthResponse.RoleInfo(user.getRole().getId(), user.getRole().getLibelle()));
    }
}
