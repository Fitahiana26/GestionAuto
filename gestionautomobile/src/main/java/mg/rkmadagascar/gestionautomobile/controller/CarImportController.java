package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.CarImportResult;
import mg.rkmadagascar.gestionautomobile.service.CarImportService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Véhicules", description = "Catalogue des véhicules : consultation publique, recherche, tri et gestion (ADMIN)")
@RestController
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarImportController {

    private final CarImportService carImportService;

    @Operation(summary = "Importer des véhicules depuis un fichier",
            description = "Importe en masse des véhicules depuis un fichier .csv ou .xlsx (10 Mo maximum). Une archive .zip d'images peut être jointe : chaque image est rattachée à la voiture dont le numéro de châssis correspond au nom du fichier (ex. CHASSIS.jpg, CHASSIS-2.png). Les lignes valides sont enregistrées avec un mouvement de stock d'entrée ; les lignes en erreur sont listées dans la réponse. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Import terminé : nombre de lignes importées, erreurs par ligne, photos rattachées et avertissements"),
            @ApiResponse(responseCode = "400", description = "Fichier absent, trop volumineux, vide, illisible ou format non accepté", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CarImportResult importCars(
        
            @Parameter(description = "Fichier .csv ou .xlsx contenant les véhicules (10 Mo maximum)") @RequestPart("file") MultipartFile file,
            @Parameter(description = "Archive .zip d'images facultative (100 Mo maximum), nommées d'après le numéro de châssis") @RequestPart(value = "images", required = false) MultipartFile images,
                    @Parameter(hidden = true) Principal principal) {
            return carImportService.importCars(file, images, principal.getName());

    }
    
        // TEMPORAIRE : à supprimer après le diagnostic
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> debug(Exception e) {
        e.printStackTrace();
        Throwable cause = e;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return ResponseEntity.status(500)
                .body(cause.getClass().getName() + " : " + cause.getMessage());
    }
}