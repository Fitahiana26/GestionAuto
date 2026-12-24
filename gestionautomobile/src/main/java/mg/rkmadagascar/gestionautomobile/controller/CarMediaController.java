package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.CarMedia;
import mg.rkmadagascar.gestionautomobile.service.CarMediaService;
import mg.rkmadagascar.gestionautomobile.service.CarMediaStorageService;
import mg.rkmadagascar.gestionautomobile.service.CarService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Tag(name = "Médias des véhicules", description = "Photos et médias rattachés aux véhicules")
@RestController
@RequestMapping("/api/car-medias")
@RequiredArgsConstructor
public class CarMediaController {

        private static final int MAX_FILES_PER_REQUEST = 20;

        private final CarMediaService service;
        private final CarMediaStorageService storageService;
        private final CarService carService;

        @Operation(summary = "Lister les médias des véhicules", description = "Retourne tous les médias de tous les véhicules. Accès public.")
        @SecurityRequirements
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Liste des médias")
        })
        @GetMapping
        public List<CarMedia> getAll() {
                return service.findAll();
        }

        @Operation(summary = "Consulter un média de véhicule", description = "Retourne un média à partir de son identifiant. Accès public.")
        @SecurityRequirements
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Média retourné"),
                        @ApiResponse(responseCode = "404", description = "Média de véhicule introuvable", content = @Content)
        })
        @GetMapping("/{id}")
        public CarMedia getById(@Parameter(description = "Identifiant du média") @PathVariable String id) {
                return service.findById(id);
        }

        @Operation(summary = "Lister les médias d'un véhicule", description = "Retourne les médias rattachés à un véhicule donné. Accès public.")
        @SecurityRequirements
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Médias du véhicule")
        })
        @GetMapping("/car/{carId}")
        public List<CarMedia> getByCarId(
                        @Parameter(description = "Identifiant du véhicule") @PathVariable String carId) {
                return service.findByCarId(carId);
        }

        @Operation(summary = "Ajouter un média à un véhicule", description = "Crée un média rattaché à un véhicule. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "Média créé"),
                        @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @PostMapping
        public ResponseEntity<CarMedia> create(@RequestBody CarMedia entity) {
                return ResponseEntity.status(HttpStatus.CREATED).body(service.create(entity));
        }

        @Operation(summary = "Téléverser des photos pour un véhicule", description = "Envoie une ou plusieurs images (JPG, PNG, GIF, WEBP) et les rattache au véhicule. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "Photos enregistrées"),
                        @ApiResponse(responseCode = "400", description = "Fichier invalide ou trop nombreux", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content),
                        @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content)
        })
        @PostMapping(value = "/car/{carId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        public ResponseEntity<List<CarMedia>> upload(
                        @Parameter(description = "Identifiant du véhicule") @PathVariable String carId,
                        @RequestParam("files") MultipartFile[] files) {

                if (files == null || files.length == 0) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aucune image envoyée.");
                }
                if (files.length > MAX_FILES_PER_REQUEST) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                        "Maximum " + MAX_FILES_PER_REQUEST + " images par envoi.");
                }

                // Lève une erreur 404 si la voiture n'existe pas.
                Car car = carService.findById(carId);

                List<String> storedUrls = new ArrayList<>();
                List<CarMedia> created = new ArrayList<>();
                try {
                        for (MultipartFile file : files) {
                                String url = storageService.store(file);
                                storedUrls.add(url);

                                CarMedia media = new CarMedia();
                                media.setUrl(url);
                                media.setCar(car);
                                created.add(service.create(media));
                        }
                } catch (RuntimeException e) {
                        // Si une image échoue, on retire les fichiers déjà écrits pour ne pas laisser
                        // de fichiers orphelins.
                        storedUrls.forEach(storageService::deleteByUrl);
                        created.forEach(media -> service.delete(media.getId()));
                        throw e;
                }

                return ResponseEntity.status(HttpStatus.CREATED).body(created);
        }

        @Operation(summary = "Modifier un média de véhicule", description = "Remplace un média existant. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Média mis à jour"),
                        @ApiResponse(responseCode = "404", description = "Média de véhicule introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @PutMapping("/{id}")
        public CarMedia update(@Parameter(description = "Identifiant du média") @PathVariable String id,
                        @RequestBody CarMedia entity) {
                return service.update(id, entity);
        }

        @Operation(summary = "Supprimer un média de véhicule", description = "Supprime définitivement un média et son fichier image. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "Média supprimé"),
                        @ApiResponse(responseCode = "404", description = "Média de véhicule introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du média") @PathVariable String id) {
                CarMedia media = service.findById(id);
                String url = media.getUrl();
                service.delete(id);
                storageService.deleteByUrl(url);
                return ResponseEntity.noContent().build();
        }
}
