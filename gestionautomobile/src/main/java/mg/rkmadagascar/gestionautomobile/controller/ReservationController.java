package mg.rkmadagascar.gestionautomobile.controller;

import mg.rkmadagascar.gestionautomobile.dto.CreateReservationRequest;
import mg.rkmadagascar.gestionautomobile.dto.ReservationCreatedResponse;
import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService service;

    @GetMapping
    public List<Reservation> getAll(Authentication authentication) {
        return service.findAllForUser(authentication.getName(), isAdministrator(authentication));
    }

    @GetMapping("/{id}")
    public Reservation getById(@PathVariable String id, Authentication authentication) {
        return service.findByIdForUser(id, authentication.getName(), isAdministrator(authentication));
    }

    @PostMapping
    public ResponseEntity<ReservationCreatedResponse> create(
            @RequestBody CreateReservationRequest request,
            Authentication authentication) {
        if (request == null || request.carId() == null || request.carId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "carId est obligatoire");
        }

        Reservation reservation = service.create(request.carId(), authentication.getName());
        ReservationCreatedResponse response = new ReservationCreatedResponse(
                reservation.getId(),
                reservation.getCar().getId(),
                reservation.getStatus().getId(),
                reservation.getStatus().getLibelle(),
                reservation.getReservationDate());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public Reservation update(@PathVariable String id, @RequestBody Reservation entity) {
        return service.update(id, entity);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private boolean isAdministrator(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    @GetMapping("/non-confirmees")
    @PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<List<Reservation>> getReservationsNonConfirmees() {
    return ResponseEntity.ok(
        service.getReservationsNonConfirmees()
    );
}

@PutMapping("/{id}/confirmer")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Reservation> confirmerReservation(
        @PathVariable String id) {

    Reservation reservation = service.confirmerReservation(id);

    return ResponseEntity.ok(reservation);
}

@GetMapping("/confirmees")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<List<Reservation>> getReservationsConfirmees() {
    return ResponseEntity.ok(
        service.getReservationsConfirmees()
    );
}

@PutMapping("/{id}/annuler")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Reservation> annulerReservation(
        @PathVariable String id) {

    Reservation reservation = service.annulerReservation(id);

    return ResponseEntity.ok(reservation);
}
}
