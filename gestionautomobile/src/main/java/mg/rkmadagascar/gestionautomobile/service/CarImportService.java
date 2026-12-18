package mg.rkmadagascar.gestionautomobile.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import mg.rkmadagascar.gestionautomobile.dto.CarImportResult;
import mg.rkmadagascar.gestionautomobile.entity.Brand;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Category;
import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.entity.MovementType;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.StockMovement;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.BrandRepository;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.CategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.FuelTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.MovementTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.StockMovementRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import mg.rkmadagascar.gestionautomobile.service.CarImportPhotoService;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
@Service
public class CarImportService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    private static final List<String> REQUIRED_HEADERS =
            List.of("nameCar", "model", "brand", "category", "fuelType", "status");

    private static final Map<String, String> HEADER_NAMES = createHeaderNames();

    private final CarRepository carRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final FuelTypeRepository fuelTypeRepository;
    private final StatusRepository statusRepository;
    private final MovementTypeRepository movementTypeRepository;
    private final StockMovementRepository stockMovementRepository;
    private UserRepository userRepository;
    private final CarImportPhotoService photoService;

    public CarImportService(
            CarRepository carRepository,
            BrandRepository brandRepository,
            CategoryRepository categoryRepository,
            FuelTypeRepository fuelTypeRepository,
            StatusRepository statusRepository,
            MovementTypeRepository movementTypeRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository,
            CarImportPhotoService photoService) {
        this.photoService = photoService;
        this.userRepository = userRepository;
        this.carRepository = carRepository;
        this.brandRepository = brandRepository;
        this.categoryRepository = categoryRepository;
        this.fuelTypeRepository = fuelTypeRepository;
        this.statusRepository = statusRepository;
        this.movementTypeRepository = movementTypeRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CarImportResult importCars(MultipartFile file, String userEmail) {
        return importCars(file, null, userEmail);
    }
    
    @Transactional
    public CarImportResult importCars(MultipartFile file, MultipartFile images, String userEmail) {
        validateFile(file);
        boolean hasImages = images != null && !images.isEmpty();
        if (hasImages) {
            photoService.validate(images);
        }
        List<ParsedRow> rows = parseFile(file);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier ne contient aucune voiture.");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Utilisateur connecté introuvable."));
        MovementType entryType = movementTypeRepository.findById("MVT001")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Le type de mouvement d'entrée MVT001 est introuvable."));

        List<Car> existingCars = carRepository.findAll();
        Set<String> existingChassisNumbers = valuesOf(existingCars, Car::getChassisNumber);
        Set<String> existingRegistrationNumbers = valuesOf(existingCars, Car::getRegistrationNumber);
        Set<String> importedChassisNumbers = new HashSet<>();
        Set<String> importedRegistrationNumbers = new HashSet<>();

        List<Brand> brands = brandRepository.findAll();
        List<Category> categories = categoryRepository.findAll();
        List<FuelType> fuelTypes = fuelTypeRepository.findAll();
        List<Status> statuses = statusRepository.findAll();

        List<Car> carsToSave = new ArrayList<>();
        List<CarImportResult.RowError> errors = new ArrayList<>();

        for (ParsedRow row : rows) {
            try {
                Car car = parseCar(row.values(), brands, categories, fuelTypes, statuses);
                String chassis = normalizeIdentifier(car.getChassisNumber());
                String registration = normalizeIdentifier(car.getRegistrationNumber());
                if (!chassis.isEmpty()
                        && (existingChassisNumbers.contains(chassis) || importedChassisNumbers.contains(chassis))) {
                    throw new ImportRowException("Numéro de châssis déjà utilisé.");
                }
                if (!registration.isEmpty()
                        && (existingRegistrationNumbers.contains(registration)
                        || importedRegistrationNumbers.contains(registration))) {
                    throw new ImportRowException("Numéro d'immatriculation déjà utilisé.");
                }
                addIfPresent(importedChassisNumbers, chassis);
                addIfPresent(importedRegistrationNumbers, registration);
                carsToSave.add(car);
            } catch (ImportRowException exception) {
                errors.add(new CarImportResult.RowError(row.rowNumber(), exception.getMessage()));
            }
        }

        if (carsToSave.isEmpty()) {
            List<String> skipped = hasImages
                    ? List.of("Aucune voiture importée : les images n'ont pas été traitées.")
                    : List.of();
            return new CarImportResult(0, List.copyOf(errors), 0, skipped);
        }

        List<Car> savedCars = carRepository.saveAll(carsToSave);
        List<StockMovement> stockMovements = new ArrayList<>();
        for (int index = 0; index < savedCars.size(); index++) {
            Car car = savedCars.get(index);
            StockMovement movement = new StockMovement();
            movement.setQuantity(1);
            movement.setMovementDate(car.getDateAdded() == null ? LocalDate.now() : car.getDateAdded());
            movement.setObservation("Entrée de stock par import");
            movement.setCar(car);
            movement.setUser(user);
            movement.setMovementType(entryType);
            stockMovements.add(movement);
        }
        stockMovementRepository.saveAll(stockMovements);

        CarImportPhotoService.PhotoImportResult photos = hasImages
                ? photoService.attach(images, savedCars)
                : new CarImportPhotoService.PhotoImportResult(0, List.of());
        return new CarImportResult(savedCars.size(), List.copyOf(errors), photos.imported(), photos.warnings());
    }

    private static void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sélectionnez un fichier à importer.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier ne doit pas dépasser 10 Mo.");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !(filename.toLowerCase(Locale.ROOT).endsWith(".csv")
                || filename.toLowerCase(Locale.ROOT).endsWith(".xlsx"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Seuls les fichiers .csv et .xlsx sont acceptés.");
        }
    }

    private List<ParsedRow> parseFile(MultipartFile file) {
        String filename = file.getOriginalFilename().toLowerCase(Locale.ROOT);
        List<List<String>> records;
        List<Integer> rowNumbers = new ArrayList<>();
        try {
            if (filename.endsWith(".csv")) {
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                records = parseCsv(content, rowNumbers);
            } else {
                records = parseWorkbook(file, rowNumbers);
            }
        } catch (IOException | EncryptedDocumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier importé.", exception);
        }
        return toParsedRows(records, rowNumbers);
    }

    private List<List<String>> parseWorkbook(MultipartFile file, List<Integer> rowNumbers) throws IOException {
        List<List<String>> records = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            if (workbook.getNumberOfSheets() == 0) {
                return records;
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            for (Row row : sheet) {
                List<String> values = new ArrayList<>();
                int cellCount = row.getLastCellNum() < 0 ? 0 : row.getLastCellNum();
                for (int cellIndex = 0; cellIndex < cellCount; cellIndex++) {
                    var cell = row.getCell(cellIndex);
                    if (cell != null && DateUtil.isCellDateFormatted(cell)) {
                        values.add(cell.getLocalDateTimeCellValue().toLocalDate().toString());
                    } else {
                        values.add(formatter.formatCellValue(cell));
                    }
                }
                if (values.stream().anyMatch(value -> !value.isBlank())) {
                    records.add(values);
                    rowNumbers.add(row.getRowNum() + 1);
                }
            }
        }
        return records;
    }

    private static List<List<String>> parseCsv(String content, List<Integer> rowNumbers) {
        String text = content.startsWith("\uFEFF") ? content.substring(1) : content;
        char delimiter = detectDelimiter(text);
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;
        int lineNumber = 1;
        int recordStartLine = 1;

        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if (inQuotes) {
                if (current == '"') {
                    if (index + 1 < text.length() && text.charAt(index + 1) == '"') {
                        cell.append('"');
                        index++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cell.append(current);
                    if (current == '\n') {
                        lineNumber++;
                    } else if (current == '\r') {
                        lineNumber++;
                        if (index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                            cell.append('\n');
                            index++;
                        }
                    }
                }
            } else if (current == '"' && cell.isEmpty()) {
                inQuotes = true;
            } else if (current == delimiter) {
                record.add(cell.toString());
                cell.setLength(0);
            } else if (current == '\n' || current == '\r') {
                record.add(cell.toString());
                cell.setLength(0);
                if (record.stream().anyMatch(value -> !value.isBlank())) {
                    records.add(record);
                    rowNumbers.add(recordStartLine);
                }
                record = new ArrayList<>();
                if (current == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                    index++;
                }
                lineNumber++;
                recordStartLine = lineNumber;
            } else {
                cell.append(current);
            }
        }
        if (inQuotes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier CSV contient un champ entre guillemets non terminé.");
        }
        record.add(cell.toString());
        if (record.stream().anyMatch(value -> !value.isBlank())) {
            records.add(record);
            rowNumbers.add(recordStartLine);
        }
        return records;
    }

    private static char detectDelimiter(String content) {
        boolean inQuotes = false;
        int commas = 0;
        int semicolons = 0;
        for (int index = 0; index < content.length(); index++) {
            char current = content.charAt(index);
            if (current == '"') {
                if (inQuotes && index + 1 < content.length() && content.charAt(index + 1) == '"') {
                    index++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (!inQuotes && (current == '\n' || current == '\r')) {
                break;
            } else if (!inQuotes && current == ',') {
                commas++;
            } else if (!inQuotes && current == ';') {
                semicolons++;
            }
        }
        return semicolons > commas ? ';' : ',';
    }

    private static List<ParsedRow> toParsedRows(List<List<String>> records, List<Integer> rowNumbers) {
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Integer, String> columns = new HashMap<>();
        List<String> header = records.get(0);
        for (int index = 0; index < header.size(); index++) {
            String canonical = HEADER_NAMES.get(normalizeHeader(header.get(index)));
            if (canonical != null) {
                if (columns.containsValue(canonical)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "La colonne " + header.get(index) + " apparaît plusieurs fois.");
                }
                columns.put(index, canonical);
            }
        }
        Set<String> foundHeaders = new HashSet<>(columns.values());
        List<String> missingHeaders = REQUIRED_HEADERS.stream()
                .filter(requiredHeader -> !foundHeaders.contains(requiredHeader))
                .toList();
        if (!missingHeaders.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Colonnes obligatoires manquantes : " + String.join(", ", missingHeaders));
        }

        List<ParsedRow> parsedRows = new ArrayList<>();
        for (int rowIndex = 1; rowIndex < records.size(); rowIndex++) {
            List<String> cells = records.get(rowIndex);
            Map<String, String> values = new HashMap<>();
            for (Map.Entry<Integer, String> column : columns.entrySet()) {
                int cellIndex = column.getKey();
                values.put(column.getValue(), cellIndex < cells.size() ? cells.get(cellIndex).trim() : "");
            }
            if (values.values().stream().allMatch(String::isBlank)) {
                continue;
            }
            parsedRows.add(new ParsedRow(rowNumbers.get(rowIndex), values));
        }
        return parsedRows;
    }

    private static Car parseCar(
            Map<String, String> values,
            List<Brand> brands,
            List<Category> categories,
            List<FuelType> fuelTypes,
            List<Status> statuses) {
        Car car = new Car();        car.setNameCar(limited(required(values, "nameCar", "nom"), "nom", 50));
        car.setModel(limited(required(values, "model", "modèle"), "modèle", 50));
        car.setDescription(limited(optional(values, "description"), "description", 50));
        car.setDateAdded(parseDate(optional(values, "dateAdded"), "date_ajout"));
        car.setPurchasePrice(parseDecimal(optional(values, "purchasePrice"), "prix_achat"));
        car.setYears(parseInteger(optional(values, "years"), "année"));
        car.setMileage(parseDecimal(optional(values, "mileage"), "kilométrage"));
        car.setColor(limited(optional(values, "color"), "couleur", 50));
        car.setChassisNumber(limited(optional(values, "chassisNumber"), "numéro de châssis", 50));
        car.setRegistrationNumber(limited(optional(values, "registrationNumber"), "immatriculation", 50));
        car.setConsumption(limited(optional(values, "consumption"), "consommation", 50));
        car.setPrice(parseDecimal(optional(values, "price"), "prix_vente"));
        car.setBrand(resolve(values.get("brand"), brands, Brand::getId, Brand::getLibelle, "marque"));
        car.setCategory(resolve(values.get("category"), categories, Category::getId, Category::getLibelle, "catégorie"));
        car.setFuelType(resolve(values.get("fuelType"), fuelTypes, FuelType::getId, FuelType::getLibelle, "carburant"));
        car.setStatus(resolve(values.get("status"), statuses, Status::getId, Status::getLibelle, "statut"));
        return car;
    }

    private static String required(Map<String, String> values, String key, String label) {
        String value = optional(values, key);
        if (value.isEmpty()) {
            throw new ImportRowException("La colonne " + label + " est obligatoire.");
        }
        return value;
    }

    private static String optional(Map<String, String> values, String key) {
        return values.getOrDefault(key, "").trim();
    }

    private static String limited(String value, String field, int maxLength) {
        if (value.length() > maxLength) {
            throw new ImportRowException(
                    "La valeur de " + field + " dépasse " + maxLength + " caractères.");
        }
        return value;
    }

    private static LocalDate parseDate(String value, String field) {
        if (value.isEmpty()) {
            return null;
        }
        for (DateTimeFormatter formatter : List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("d/M/yyyy"),
                DateTimeFormatter.ofPattern("d-M-yyyy"))) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
                // Try the next supported date format.
            }
        }
        throw new ImportRowException("Date invalide pour " + field + " : " + value + ".");
    }

    private static Integer parseInteger(String value, String field) {
        if (value.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(value).intValueExact();
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new ImportRowException("Nombre entier invalide pour " + field + " : " + value + ".");
        }
    }

    private static BigDecimal parseDecimal(String value, String field) {
        if (value.isEmpty()) {
            return null;
        }
        String normalized = value.replace(" ", "");
        if (normalized.contains(",") && normalized.contains(".")) {
            normalized = normalized.lastIndexOf(',') > normalized.lastIndexOf('.')
                    ? normalized.replace(".", "").replace(',', '.')
                    : normalized.replace(",", "");
        } else {
            normalized = normalized.replace(',', '.');
        }
        try {
            BigDecimal amount = new BigDecimal(normalized).setScale(2, RoundingMode.HALF_UP);
            if (amount.precision() > 15) {
                throw new ImportRowException("La valeur de " + field + " dépasse la précision autorisée.");
            }
            return amount;
        } catch (NumberFormatException exception) {
            throw new ImportRowException("Nombre invalide pour " + field + " : " + value + ".");
        }
    }

    private static <T> T resolve(
            String value,
            List<T> entities,
            Function<T, String> id,
            Function<T, String> label,
            String field) {
        String identifier = value == null ? "" : value.trim();
        if (identifier.isEmpty()) {
            throw new ImportRowException("La colonne " + field + " est obligatoire.");
        }
        List<T> matches = entities.stream()
                .filter(entity -> (id.apply(entity) != null && identifier.equalsIgnoreCase(id.apply(entity)))
                        || (label.apply(entity) != null && identifier.equalsIgnoreCase(label.apply(entity).trim())))
                .toList();
        if (matches.isEmpty()) {
            throw new ImportRowException("Référence " + field + " introuvable : " + identifier + ".");
        }
        if (matches.size() > 1) {
            throw new ImportRowException("Référence " + field + " ambiguë : " + identifier + ".");
        }
        return matches.get(0);
    }

    private static Set<String> valuesOf(List<Car> cars, Function<Car, String> valueGetter) {
        Set<String> values = new HashSet<>();
        for (Car car : cars) {
            addIfPresent(values, normalizeIdentifier(valueGetter.apply(car)));
        }
        return values;
    }

    private static String normalizeIdentifier(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private static void addIfPresent(Set<String> values, String value) {
        if (!value.isEmpty()) {
            values.add(value);
        }
    }

    private static String normalizeHeader(String header) {
        return Normalizer.normalize(header.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9]", "")
                .toLowerCase(Locale.ROOT);
    }

    private static Map<String, String> createHeaderNames() {
        Map<String, String> names = new HashMap<>();
        addHeaderAliases(names, "nameCar", "nom", "nomvoiture", "namecar");
        addHeaderAliases(names, "model", "modele", "model");
        addHeaderAliases(names, "description", "description");
        addHeaderAliases(names, "dateAdded", "dateajout", "dateadded");
        addHeaderAliases(names, "purchasePrice", "prixachat", "purchaseprice");
        addHeaderAliases(names, "years", "annee", "years");
        addHeaderAliases(names, "mileage", "kilometrage", "mileage");
        addHeaderAliases(names, "color", "couleur", "color");
        addHeaderAliases(names, "chassisNumber", "numerochassis", "chassisnumber");
        addHeaderAliases(names, "registrationNumber", "immatriculation", "registrationnumber");
        addHeaderAliases(names, "consumption", "consommation", "consumption");
        addHeaderAliases(names, "price", "prixvente", "price");
        addHeaderAliases(names, "brand", "marque", "brand", "brandid");
        addHeaderAliases(names, "category", "categorie", "category", "categoryid");
        addHeaderAliases(names, "fuelType", "carburant", "fueltype", "fueltypeid");
        addHeaderAliases(names, "status", "statut", "status", "statusid");
        return Map.copyOf(names);
    }

    private static void addHeaderAliases(Map<String, String> names, String field, String... aliases) {
        for (String alias : aliases) {
            names.put(normalizeHeader(alias), field);
        }
    }

    private record ParsedRow(int rowNumber, Map<String, String> values) {
    }

    private static final class ImportRowException extends RuntimeException {
        private ImportRowException(String message) {
            super(message);
        }
    }
}
