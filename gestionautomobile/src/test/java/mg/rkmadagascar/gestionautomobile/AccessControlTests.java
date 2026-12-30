package mg.rkmadagascar.gestionautomobile;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import mg.rkmadagascar.gestionautomobile.config.SuperAdminInitializer;
import mg.rkmadagascar.gestionautomobile.entity.*;
import mg.rkmadagascar.gestionautomobile.repository.*;
import mg.rkmadagascar.gestionautomobile.service.CarMediaStorageService;
import mg.rkmadagascar.gestionautomobile.service.JwtService;
import mg.rkmadagascar.gestionautomobile.service.PermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** Droits réels de chaque rôle, vérifiés à travers l'API. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AccessControlTests {

    private static final String PASSWORD = "mot-de-passe-123";

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserPermissionRepository permissionRepository;
    @Autowired private ActivityLogRepository activityLogRepository;
    @Autowired private StatusRepository statusRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private FuelTypeRepository fuelTypeRepository;
    @Autowired private CarRepository carRepository;
    @Autowired private SaleRepository saleRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PaymentStatusRepository paymentStatusRepository;
    @Autowired private PaymentCategoryRepository paymentCategoryRepository;
    @Autowired private PermissionService permissionService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private CarMediaStorageService homeImageStorage;

    private MockMvc mockMvc;
    private User superAdmin;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        superAdmin = user("super@example.test", "SUPER_ADMIN");
    }

    @Test
    void eachModuleActionIsCheckedByTheApi() throws Exception {
        User accountant = user("comptable@example.test", "COMPTABLE", "DEPENSES_CONSULTER");
        call(accountant, get("/api/expences")).andExpect(status().isOk());
        call(accountant, delete("/api/expences/EXP999")).andExpect(status().isForbidden());

        for (String path : List.of("/api/sales", "/api/payments", "/api/payments/lister", "/api/users",
                "/api/messages", "/api/documents", "/api/invoices", "/api/stock-movements", "/api/reservations",
                "/api/entreprise", "/api/roles", "/api/admin/cars", "/api/dashboard/stats?from=2026-01-01&to=2026-12-31",
                "/api/dashboard/series?from=2026-01-01&to=2026-12-31", "/api/admin/users", "/api/admin/permissions",
                "/api/admin/activities")) {
            call(accountant, get(path)).andExpect(status().isForbidden());
        }
        for (String path : List.of("/api/cars", "/api/sales", "/api/faqs", "/api/brands", "/api/roles",
                "/api/expences", "/api/users", "/api/users/clients", "/api/reservations", "/api/reservations/admin",
                "/api/payments", "/api/contracts/generate/SAL001", "/api/admin/users")) {
            call(accountant, json(post(path), "{}")).andExpect(status().isForbidden());
        }

        permissionService.replace(accountant, List.of("DEPENSES_SUPPRIMER"));
        call(accountant, delete("/api/expences/EXP999")).andExpect(status().isNotFound());
    }

    @Test
    void depositNeedsBothSaleAndPaymentRights() throws Exception {
        User user = user("acompte@example.test", "COMPTABLE", "PAIEMENTS_CREER");
        call(user, multipart("/api/payments/acompte")).andExpect(status().isForbidden());
        permissionService.replace(user, List.of("PAIEMENTS_CREER", "VENTES_CREER"));
        call(user, multipart("/api/payments/acompte")).andExpect(status().isBadRequest());
    }

    @Test
    void superAdminHasFullAccessAndClientsKeepTheirs() throws Exception {
        for (String path : List.of("/api/sales", "/api/users", "/api/entreprise", "/api/reservations",
                "/api/admin/users", "/api/admin/activities")) {
            call(superAdmin, get(path)).andExpect(status().is2xxSuccessful());
        }
        User client = user("client-acces@example.test", "CLIENT");
        call(client, get("/api/reservations")).andExpect(status().isOk());
        call(client, json(post("/api/messages"), "{\"message\":\"Bonjour\"}")).andExpect(status().isCreated());
        call(client, get("/api/statuses")).andExpect(status().isForbidden());
        call(client, get("/api/sales")).andExpect(status().isForbidden());

        // Des lignes restées en base ne donnent aucun droit à un client
        permissionRepository.save(new UserPermission(client.getId(), "VENTES", "CONSULTER"));
        call(client, get("/api/sales")).andExpect(status().isForbidden());
    }

    @Test
    void superAdminCreatesCommercialWithMandatoryClientAccess() throws Exception {
        String body = call(superAdmin, json(post("/api/admin/users"), """
                {"name":"Rabe","email":"rabe@example.test","password":"%s","role":"COMMERCIAL",
                 "permissions":["RESERVATIONS_CREER"]}""".formatted(PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("COMMERCIAL"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.permissions", hasItems("RESERVATIONS_CONSULTER", "RESERVATIONS_CREER",
                        "UTILISATEURS_CONSULTER", "UTILISATEURS_CREER")))
                .andExpect(jsonPath("$.permissions", hasSize(4)))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        // Retirer l'accès aux clients est impossible pour un commercial
        call(superAdmin, json(put("/api/admin/users/" + id + "/permissions"), "{\"permissions\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions", hasSize(2)));

        User rabe = userRepository.findById(id).orElseThrow();
        call(rabe, json(post("/api/users/clients"), "{\"name\":\"Client\",\"contact\":\"0340000000\"}"))
                .andExpect(status().isOk());
        call(rabe, get("/api/auth/me"))
                .andExpect(jsonPath("$.permissions", hasItem("UTILISATEURS_CREER")));
        call(rabe, get("/api/reservations")).andExpect(status().isForbidden());

        call(superAdmin, json(post("/api/admin/users"),
                "{\"name\":\"X\",\"email\":\"x@example.test\",\"password\":\"" + PASSWORD + "\",\"role\":\"SUPER_ADMIN\"}"))
                .andExpect(status().isBadRequest());
        call(superAdmin, json(put("/api/admin/users/" + id + "/permissions"), "{\"permissions\":[\"INCONNUE\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nobodyCanRaiseTheirOwnRights() throws Exception {
        User admin = user("admin@example.test", "ADMIN");
        permissionService.replace(admin, PermissionService.allPermissions());
        String adminRole = role("ADMIN").getId();
        User client = user("cible@example.test", "CLIENT");

        call(admin, json(put("/api/admin/users/" + admin.getId()), "{\"role\":\"COMPTABLE\"}"))
                .andExpect(status().isForbidden());
        call(admin, json(put("/api/admin/users/" + admin.getId() + "/permissions"), "{\"permissions\":[]}"))
                .andExpect(status().isForbidden());
        // Ancienne API : ni son propre compte, ni un collègue, ni la promotion d'un client
        for (User target : List.of(admin, superAdmin)) {
            call(admin, json(put("/api/users/" + target.getId()), "{\"password\":\"nouveau-pass-1\"}"))
                    .andExpect(status().isNotFound());
            call(admin, delete("/api/users/" + target.getId())).andExpect(status().isNotFound());
        }
        call(admin, json(put("/api/users/" + client.getId()), "{\"roleId\":\"" + adminRole + "\"}"))
                .andExpect(status().isForbidden());
        call(admin, json(post("/api/users"), "{\"name\":\"X\",\"email\":\"x@example.test\",\"password\":\""
                + PASSWORD + "\",\"roleId\":\"" + adminRole + "\"}")).andExpect(status().isForbidden());
        call(admin, get("/api/users"))
                .andExpect(jsonPath("$[*].email", hasItem("cible@example.test")))
                .andExpect(jsonPath("$[*].email", not(hasItem("super@example.test"))));
        // Renommer CLIENT en ADMIN promouvrait tous les clients
        String clientRole = role("CLIENT").getId();
        call(admin, json(put("/api/roles/" + clientRole), "{\"libelle\":\"ADMIN\"}")).andExpect(status().isForbidden());
        call(superAdmin, json(put("/api/roles/" + clientRole), "{\"libelle\":\"ADMIN\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void superAdminAccountIsProtected() throws Exception {
        String url = "/api/admin/users/" + superAdmin.getId();
        call(superAdmin, json(put(url + "/statut"), "{\"actif\":false}")).andExpect(status().isConflict());
        call(superAdmin, json(put(url), "{\"role\":\"ADMIN\"}")).andExpect(status().isConflict());
        call(superAdmin, delete("/api/users/" + superAdmin.getId())).andExpect(status().isConflict());
        assertTrue(userRepository.findById(superAdmin.getId()).orElseThrow().isActif());

        // Il peut changer son email : la session continue avec un nouveau cookie
        call(superAdmin, json(put(url), "{\"email\":\"nouveau-super@example.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUPER_ADMIN"))
                .andExpect(header().string("Set-Cookie", containsString("access_token=")));
    }

    @Test
    void disabledAccountLosesItsSessionAndCannotLogIn() throws Exception {
        User user = user("inactif@example.test", "COMPTABLE", "VENTES_CONSULTER");
        call(user, get("/api/sales")).andExpect(status().isOk());
        String url = "/api/admin/users/" + user.getId();
        call(superAdmin, json(put(url + "/statut"), "{\"actif\":false}")).andExpect(status().isOk());
        call(user, get("/api/sales")).andExpect(status().isUnauthorized());
        login("inactif@example.test", PASSWORD, 403);
        login("inactif@example.test", "mauvais-mot-de-passe", 401);

        call(superAdmin, json(put(url + "/statut"), "{\"actif\":true}")).andExpect(status().isOk());
        call(superAdmin, json(put(url + "/mot-de-passe"), "{\"password\":\"tout-nouveau-1\"}"))
                .andExpect(status().isNoContent());
        login("inactif@example.test", PASSWORD, 401);
        login("inactif@example.test", "tout-nouveau-1", 200);
    }

    @Test
    void purchasePriceAndProfitAreOnlyForSuperAdmin() throws Exception {
        Sale sale = sale();
        User admin = user("prix@example.test", "ADMIN");
        permissionService.replace(admin, PermissionService.allPermissions());
        String carUrl = "/api/admin/cars/" + sale.getCar().getId();
        String stats = "/api/dashboard/stats?from=2026-01-01&to=2030-12-31";

        call(superAdmin, get(carUrl)).andExpect(jsonPath("$.purchasePrice").value(800));
        call(superAdmin, get("/api/sales/" + sale.getId())).andExpect(jsonPath("$.car.purchasePrice").value(800));
        call(superAdmin, get(stats)).andExpect(jsonPath("$.benefice").value(200));
        call(admin, get(carUrl)).andExpect(jsonPath("$.purchasePrice").value(nullValue()));
        call(admin, get("/api/sales/" + sale.getId())).andExpect(jsonPath("$.car.purchasePrice").value(nullValue()));
        call(admin, get(stats)).andExpect(jsonPath("$.chiffreAffaires").value(1000))
                .andExpect(jsonPath("$.benefice").value(nullValue()));

        // Un ADMIN qui modifie la voiture sans voir le prix d'achat ne l'efface pas
        String car = call(admin, get(carUrl)).andReturn().getResponse().getContentAsString();
        call(admin, json(put("/api/cars/" + sale.getCar().getId()), car)).andExpect(status().isOk());
        assertEquals(0, new BigDecimal("800").compareTo(
                carRepository.findById(sale.getCar().getId()).orElseThrow().getPurchasePrice()));
    }

    @Test
    void paymentProofsRequirePaymentRights() throws Exception {
        Path file = Path.of("uploads", "payments", "test-acces.png");
        Files.createDirectories(file.getParent());
        Files.write(file, new byte[] {1, 2, 3});
        try {
            Payment payment = payment("/uploads/payments/test-acces.png");
            String url = "/api/payments/" + payment.getId() + "/justificatif";
            mockMvc.perform(get("/uploads/payments/test-acces.png")).andExpect(status().isNotFound());
            mockMvc.perform(get("/uploads/PAYMENTS/test-acces.png")).andExpect(status().isNotFound());
            mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
            call(user("sans-paiement@example.test", "COMPTABLE", "VENTES_CONSULTER"), get(url))
                    .andExpect(status().isForbidden());
            call(user("avec-paiement@example.test", "COMPTABLE", "PAIEMENTS_CONSULTER"), get(url))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_PNG))
                    .andExpect(content().bytes(new byte[] {1, 2, 3}));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void homeImagesArePublicButOnlySettingsRightsCanChangeThem() throws Exception {
        String url = "/api/hero-slides/2";
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0, 0, 0, 0, 0, 0, 0, 0};
        MockMultipartFile image = new MockMultipartFile("image", "accueil.png", "image/png", png);
        User editor = user("accueil@example.test", "ADMIN", "PARAMETRES_MODIFIER");
        User reader = user("lecteur@example.test", "ADMIN", "PARAMETRES_CONSULTER");

        mockMvc.perform(get("/api/hero-slides")).andExpect(status().isOk());
        mockMvc.perform(multipart(HttpMethod.PUT, url).file(image)).andExpect(status().isUnauthorized());
        call(reader, multipart(HttpMethod.PUT, url).file(image)).andExpect(status().isForbidden());
        call(editor, multipart(HttpMethod.PUT, url).param("title", "Sans image")).andExpect(status().isBadRequest());
        call(editor, multipart(HttpMethod.PUT, "/api/hero-slides/6").file(image)).andExpect(status().isBadRequest());
        call(editor, multipart(HttpMethod.PUT, url).file(image).param("title", "x".repeat(121)))
                .andExpect(status().isBadRequest());
        call(editor, multipart(HttpMethod.PUT, url)
                .file(new MockMultipartFile("image", "faux.png", "image/png", "<script>alert(1)</script>".getBytes())))
                .andExpect(status().isBadRequest());

        String first = imageUrl(call(editor, multipart(HttpMethod.PUT, url).file(image).param("title", " Tucson ")));
        String second = null;
        try {
            mockMvc.perform(get(first)).andExpect(status().isOk()).andExpect(content().bytes(png));
            // Changer le texte garde l'image ; changer l'image supprime l'ancien fichier
            assertEquals(first, imageUrl(call(editor, multipart(HttpMethod.PUT, url).param("title", "Prado"))));
            second = imageUrl(call(editor, multipart(HttpMethod.PUT, url).file(image).param("title", "Prado")));
            mockMvc.perform(get(first)).andExpect(status().isNotFound());
            mockMvc.perform(get("/api/hero-slides")).andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].title").value("Prado"));

            call(editor, delete(url)).andExpect(status().isForbidden());
            call(superAdmin, delete(url)).andExpect(status().isNoContent());
            mockMvc.perform(get(second)).andExpect(status().isNotFound());
        } finally {
            homeImageStorage.deleteByUrl(first);
            homeImageStorage.deleteByUrl(second);
        }
    }

    @Test
    void videosAreListedForAllButOnlyContentRightsCanAddOrDeleteThem() throws Exception {
        String video = "{\"url\":\"https://www.facebook.com/reel/123\",\"description\":\"Essai\"}";
        User reader = user("videos-lecture@example.test", "ADMIN", "CONTENU_SITE_CONSULTER");
        User editor = user("videos-suppression@example.test", "ADMIN", "CONTENU_SITE_SUPPRIMER");
        call(reader, json(post("/api/medias/videos"), video)).andExpect(status().isForbidden());

        String response = call(superAdmin, json(post("/api/medias/videos"), video))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = response.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");
        mockMvc.perform(get("/api/medias/" + id)).andExpect(status().isOk());

        mockMvc.perform(delete("/api/medias/" + id)).andExpect(status().isUnauthorized());
        call(reader, delete("/api/medias/" + id)).andExpect(status().isForbidden());
        call(editor, delete("/api/medias/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/medias/" + id)).andExpect(status().isNotFound());
        call(editor, delete("/api/medias/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void activitiesRecordChangesRefusalsAndLoginsWithoutPasswords() throws Exception {
        User user = user("trace@example.test", "COMPTABLE");
        login("trace@example.test", PASSWORD, 200);
        call(user, delete("/api/sales/SAL999")).andExpect(status().isForbidden());
        String url = "/api/admin/users/" + user.getId();
        call(superAdmin, json(put(url + "/permissions"), "{\"permissions\":[\"VENTES_CONSULTER\"]}"));
        call(superAdmin, json(put(url + "/mot-de-passe"), "{\"password\":\"secret-a-cacher\"}"));

        call(superAdmin, get("/api/admin/activities?userId=" + user.getId()))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].action", hasItems("CONNEXION", "SUPPRIMER")))
                .andExpect(jsonPath("$.items[*].statut", hasItems(200, 403)));
        Set<String> details = activityLogRepository.findAll().stream()
                .map(ActivityLog::getDetail).collect(Collectors.toSet());
        assertTrue(details.contains("Permissions de trace@example.test | ajouté : VENTES_CONSULTER"), details.toString());
        assertTrue(details.stream().noneMatch(detail -> detail.contains("secret-a-cacher")));
    }

    @Test
    void startupKeepsExistingAdminsWorkingAndNeverPromotesAClient() {
        userRepository.delete(superAdmin);
        User oldAdmin = user("ancien-admin@example.test", "ADMIN");
        User impostor = user("chef@example.test", "CLIENT");

        initializer("chef@example.test", PASSWORD).run(null);
        assertEquals(PermissionService.allPermissions(), permissionService.findPermissions(oldAdmin));
        assertEquals("CLIENT", impostor.getRole().getLibelle());

        initializer("vrai-chef@example.test", PASSWORD).run(null);
        User created = userRepository.findByEmail("vrai-chef@example.test").orElseThrow();
        assertEquals("SUPER_ADMIN", created.getRole().getLibelle());

        // Une fois le Super Administrateur en place, un redémarrage ne rend pas les droits retirés
        permissionService.replace(oldAdmin, List.of());
        initializer("autre@example.test", PASSWORD).run(null);
        assertTrue(permissionService.findPermissions(oldAdmin).isEmpty());
        assertTrue(userRepository.findByEmail("autre@example.test").isEmpty());
    }

    // ---------- Outils ----------

    private static String imageUrl(org.springframework.test.web.servlet.ResultActions result) throws Exception {
        return JsonPath.read(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
                "$.imageUrl");
    }

    private SuperAdminInitializer initializer(String email, String password) {
        return new SuperAdminInitializer(
                userRepository, roleRepository, permissionService, passwordEncoder, email, password);
    }

    private org.springframework.test.web.servlet.ResultActions call(
            User user, org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder<?> request)
            throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + jwtService.generateToken(user)));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private void login(String email, String password, int expectedStatus) throws Exception {
        mockMvc.perform(json(post("/api/auth/login"),
                        "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}")
                        .with(request -> {
                            request.setRemoteAddr("10.77.0.1");
                            return request;
                        }))
                .andExpect(status().is(expectedStatus));
    }

    private User user(String email, String roleName, String... permissions) {
        User user = new User();
        user.setId(String.format("USR%03d", userRepository.nextIdNumber()));
        user.setName("Test");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRole(role(roleName));
        userRepository.saveAndFlush(user);
        if (permissions.length > 0) {
            permissionService.replace(user, List.of(permissions));
        }
        return user;
    }

    private Role role(String libelle) {
        return roleRepository.findByLibelleIgnoreCase(libelle).orElseGet(() -> {
            Role role = new Role();
            role.setLibelle(libelle);
            return roleRepository.save(role);
        });
    }

    private Sale sale() {
        Brand brand = new Brand();
        brand.setLibelle("Toyota");
        Category category = new Category();
        category.setLibelle("Berline");
        FuelType fuelType = new FuelType();
        fuelType.setLibelle("Essence");
        Status status = new Status();
        status.setId("ST001");
        status.setLibelle("Disponible");
        Car car = new Car();
        car.setModel("Corolla");
        car.setDateAdded(LocalDate.now());
        car.setPrice(new BigDecimal("1000"));
        car.setPurchasePrice(new BigDecimal("800"));
        car.setBrand(brandRepository.save(brand));
        car.setCategory(categoryRepository.save(category));
        car.setFuelType(fuelTypeRepository.save(fuelType));
        car.setStatus(statusRepository.save(status));
        Sale sale = new Sale();
        sale.setId("SAL901");
        sale.setCar(carRepository.save(car));
        sale.setUser(user("acheteur@example.test", "CLIENT"));
        sale.setSellingPrice(new BigDecimal("1000"));
        sale.setDateOfSale(LocalDate.now());
        return saleRepository.saveAndFlush(sale);
    }

    private Payment payment(String proofUrl) {
        PaymentStatus partial = new PaymentStatus();
        partial.setLibelle("PARTIEL");
        PaymentCategory cash = new PaymentCategory();
        cash.setPaymentCategory("Espèces");
        Payment payment = new Payment();
        payment.setId("PAY901");
        payment.setSale(sale());
        payment.setMontant(new BigDecimal("100"));
        payment.setPaymentStatus(paymentStatusRepository.save(partial));
        payment.setPaymentCategory(paymentCategoryRepository.save(cash));
        payment.setJustificatifUrl(proofUrl);
        return paymentRepository.saveAndFlush(payment);
    }
}
