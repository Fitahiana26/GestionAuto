package mg.rkmadagascar.gestionautomobile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mg.rkmadagascar.gestionautomobile.config.RequestSizeLimitFilter;
import mg.rkmadagascar.gestionautomobile.entity.Brand;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.CarMedia;
import mg.rkmadagascar.gestionautomobile.entity.Category;
import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.entity.Payment;
import mg.rkmadagascar.gestionautomobile.entity.PaymentCategory;
import mg.rkmadagascar.gestionautomobile.entity.PaymentStatus;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.Status;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.BrandRepository;
import mg.rkmadagascar.gestionautomobile.repository.CarMediaRepository;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.CategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.FuelTypeRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentCategoryRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentStatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.StatusRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;
import mg.rkmadagascar.gestionautomobile.service.PermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SecurityHardeningTests {

    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern COOKIE_TOKEN = Pattern.compile("access_token=([^;]*)");
    /** Une IP différente par inscription : les limites par IP ne se mélangent pas entre tests. */
    private static final AtomicInteger IP_COUNTER = new AtomicInteger(1);
    private static final AtomicInteger SALE_ID_COUNTER = new AtomicInteger(1);

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private UserRepository userRepository;
    @Autowired private PermissionService permissionService;
    @Autowired private RoleRepository roleRepository;
    @Autowired private StatusRepository statusRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private FuelTypeRepository fuelTypeRepository;
    @Autowired private CarRepository carRepository;
    @Autowired private CarMediaRepository carMediaRepository;
    @Autowired private SaleRepository saleRepository;
    @Autowired private PaymentStatusRepository paymentStatusRepository;
    @Autowired private PaymentCategoryRepository paymentCategoryRepository;
    @Autowired private PaymentRepository paymentRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    // ---------- Point 3 : données internes des voitures ----------

    @Test
    void publicCatalogHidesInternalCarDataButAdminSeesIt() throws Exception {
        Car car = car("ST001");
        CarMedia media = new CarMedia();
        media.setUrl("https://example.test/photo.jpg");
        media.setCar(car);
        carMediaRepository.save(media);

        mockMvc.perform(get("/api/cars"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").isNotEmpty())
                .andExpect(jsonPath("$[*].purchasePrice").doesNotExist())
                .andExpect(jsonPath("$[*].chassisNumber").doesNotExist())
                .andExpect(jsonPath("$[*].registrationNumber").doesNotExist());
        mockMvc.perform(get("/api/cars/" + car.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").exists())
                .andExpect(jsonPath("$.brand.libelle").value("Toyota"))
                .andExpect(jsonPath("$.purchasePrice").doesNotExist());
        mockMvc.perform(get("/api/cars/search").param("keyword", "corolla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].purchasePrice").doesNotExist());
        mockMvc.perform(get("/api/car-medias/car/" + car.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].car.id").value(car.getId()))
                .andExpect(jsonPath("$[0].car.purchasePrice").doesNotExist())
                .andExpect(jsonPath("$[0].car.chassisNumber").doesNotExist());

        String client = register("catalog-client@example.test", "client-password-1");
        mockMvc.perform(get("/api/admin/cars").header("Authorization", bearer(client)))
                .andExpect(status().isForbidden());

        String admin = registerAdmin("catalog-admin@example.test");
        mockMvc.perform(get("/api/admin/cars/" + car.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchasePrice").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.chassisNumber").value("CH-TEST-1"));

        // Le prix d'achat est réservé au Super Administrateur
        User superAdmin = userRepository.findByEmail("catalog-admin@example.test").orElseThrow();
        superAdmin.setRole(role("SUPER_ADMIN"));
        userRepository.save(superAdmin);
        mockMvc.perform(get("/api/admin/cars/" + car.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchasePrice").value(800));
    }

    // ---------- Point 8 : identifiants et tentatives de connexion ----------

    @Test
    void weakPasswordsAndInvalidEmailsAreRejected() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Weak\",\"email\":\"weak@example.test\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/register").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bad\",\"email\":\"pas-un-email\",\"password\":\"long-enough-123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emailsAreCaseInsensitiveAndUnique() throws Exception {
        register("Mixed.Case@Example.test", "client-password-1");
        User registeredUser = userRepository.findByEmail("mixed.case@example.test").orElseThrow();
        assertTrue(registeredUser.getId().matches("USR\\d+"));

        mockMvc.perform(post("/api/auth/register").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dup\",\"email\":\"MIXED.case@example.test\",\"password\":\"client-password-1\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/auth/login").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"MIXED.CASE@example.test\",\"password\":\"client-password-1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void loginIsBlockedAfterFiveFailures() throws Exception {
        register("bruteforce@example.test", "right-password-1");
        RequestPostProcessor attackerIp = ip("10.250.0.1");
        for (int attempt = 1; attempt <= 5; attempt++) {
            mockMvc.perform(post("/api/auth/login").with(attackerIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"bruteforce@example.test\",\"password\":\"wrong-" + attempt + "\"}"))
                    .andExpect(status().isUnauthorized());
        }
        // Même le bon mot de passe est refusé pendant le blocage
        mockMvc.perform(post("/api/auth/login").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bruteforce@example.test\",\"password\":\"right-password-1\"}"))
                .andExpect(status().isTooManyRequests());
    }

    // ---------- Point 16 : cookie HttpOnly + protection CSRF ----------

    @Test
    void sessionCookieIsHttpOnlyAndWritesNeedCsrfHeader() throws Exception {
        register("cookie-client@example.test", "client-password-1");
        MvcResult login = mockMvc.perform(post("/api/auth/login").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cookie-client@example.test\",\"password\":\"client-password-1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String setCookie = login.getResponse().getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("HttpOnly"), setCookie);
        assertTrue(setCookie.contains("SameSite=Strict"), setCookie);
        assertTrue(setCookie.contains("Path=/api"), setCookie);
        Matcher matcher = COOKIE_TOKEN.matcher(setCookie);
        assertTrue(matcher.find());
        Cookie session = new Cookie("access_token", matcher.group(1));

        mockMvc.perform(get("/api/auth/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("cookie-client@example.test"));

        // Écriture par cookie sans l'en-tête : refusée (ce que ferait un site tiers)
        mockMvc.perform(post("/api/messages").cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Bonjour\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/messages").cookie(session)
                        .header("X-Requested-With", "XMLHttpRequest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Bonjour\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("Max-Age=0")));
    }

    // ---------- Point 4 : comptes créés par l'admin ----------

    @Test
    void adminCreatedUsersHaveHashedPasswordsAndPartialUpdatesKeepData() throws Exception {
        String admin = registerAdmin("users-admin@example.test");
        Role clientRole = role("CLIENT");

        MvcResult created = mockMvc.perform(post("/api/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rakoto\",\"email\":\"Rakoto@Example.test\",\"password\":\"created-password-1\","
                                + "\"cin\":\"101 202 303\",\"roleId\":\"" + clientRole.getId() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();
        String userId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        User stored = userRepository.findById(userId).orElseThrow();
        assertEquals("rakoto@example.test", stored.getEmail());
        assertTrue(stored.getPassword().startsWith("$2"), "Le mot de passe doit être haché en BCrypt");

        mockMvc.perform(put("/api/users/" + userId).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contact\":\"034 00 000 00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rakoto"))
                .andExpect(jsonPath("$.cin").value("101 202 303"))
                .andExpect(jsonPath("$.contact").value("034 00 000 00"));

        mockMvc.perform(post("/api/auth/login").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rakoto@example.test\",\"password\":\"created-password-1\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/users/" + userId).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"court\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Point 11 : réservations et messages ----------

    @Test
    void reservationsCannotTargetSoldCarsOrBeDuplicated() throws Exception {
        carStatus("ST009");
        Car soldCar = car("ST003");
        Car availableCar = car("ST001");
        String client = register("reservation-client@example.test", "client-password-1");

        mockMvc.perform(post("/api/reservations").header("Authorization", bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carId\":\"" + soldCar.getId() + "\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/reservations").header("Authorization", bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carId\":\"" + availableCar.getId() + "\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/reservations").header("Authorization", bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carId\":\"" + availableCar.getId() + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void messagesAreLengthLimited() throws Exception {
        String client = register("message-client@example.test", "client-password-1");
        mockMvc.perform(post("/api/messages").header("Authorization", bearer(client))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + "a".repeat(2001) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Points 7 et 14 : paiements ----------

    @Test
    void paymentAmountsStayConsistent() throws Exception {
        String admin = registerAdmin("payments-admin@example.test");
        carStatus("ST002"); // un acompte fait passer la voiture en "Réservé"
        Sale sale = sale(new BigDecimal("1000"));
        PaymentStatus partial = new PaymentStatus();
        partial.setLibelle("PARTIEL");
        paymentStatusRepository.save(partial);
        PaymentCategory cash = new PaymentCategory();
        cash.setPaymentCategory("Espèces");
        cash = paymentCategoryRepository.save(cash);

        MvcResult paid = mockMvc.perform(post("/api/payments").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"saleId\":\"" + sale.getId() + "\",\"montant\":300,\"paymentCategoryId\":\""
                                + cash.getId() + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String paymentId = JsonPath.read(paid.getResponse().getContentAsString(), "$.id");
        assertEquals(0, new BigDecimal("700").compareTo(saleRepository.findById(sale.getId()).orElseThrow().getRemainingAmount()));

        // Dépasser le reste à payer : 400, plus 500
        mockMvc.perform(post("/api/payments").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"saleId\":\"" + sale.getId() + "\",\"montant\":800,\"paymentCategoryId\":\""
                                + cash.getId() + "\"}"))
                .andExpect(status().isBadRequest());

        // Le montant d'un paiement ne se modifie pas après coup
        mockMvc.perform(put("/api/payments/" + paymentId).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"montant\":5}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/payments/" + paymentId).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"referencePayment\":\"REF-CORRIGEE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referencePayment").value("REF-CORRIGEE"))
                .andExpect(jsonPath("$.montant").value(300));

        // Le reste à payer envoyé par le client est ignoré
        mockMvc.perform(put("/api/sales/" + sale.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remainingAmount\":0}"))
                .andExpect(status().isOk());
        assertEquals(0, new BigDecimal("700").compareTo(saleRepository.findById(sale.getId()).orElseThrow().getRemainingAmount()));

        // Supprimer le paiement remet le reste à payer à jour
        mockMvc.perform(delete("/api/payments/" + paymentId).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        assertNull(saleRepository.findById(sale.getId()).orElseThrow().getRemainingAmount());
    }

    @Test
    void historicalPaymentsAreIncludedWhenRemainingAmountIsMissing() throws Exception {
        String admin = registerAdmin("legacy-payments-admin@example.test");
        Sale sale = sale(new BigDecimal("1000"));
        PaymentStatus partial = new PaymentStatus();
        partial.setLibelle("PARTIEL");
        partial = paymentStatusRepository.save(partial);
        PaymentCategory cash = new PaymentCategory();
        cash.setPaymentCategory("Espèces");
        cash = paymentCategoryRepository.save(cash);

        Payment historical = new Payment();
        historical.setId("PAY999");
        historical.setSale(sale);
        historical.setMontant(new BigDecimal("1000"));
        historical.setPaymentStatus(partial);
        historical.setPaymentCategory(cash);
        paymentRepository.save(historical);

        mockMvc.perform(post("/api/payments").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"saleId\":\"" + sale.getId() + "\",\"montant\":1,\"paymentCategoryId\":\""
                                + cash.getId() + "\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Point 15 : documents et taille des requêtes ----------

    @Test
    void documentListsDoNotCarryContentAndDownloadIsAnAttachment() throws Exception {
        String admin = registerAdmin("documents-admin@example.test");
        Sale sale = sale(new BigDecimal("1000"));
        String base64 = java.util.Base64.getEncoder().encodeToString("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));

        MvcResult created = mockMvc.perform(post("/api/documents/sales/" + sale.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"../contrat.html\",\"contentType\":\"text/html\",\"contentBase64\":\"" + base64 + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document").doesNotExist())
                .andReturn();
        String documentId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/documents").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").isNotEmpty())
                .andExpect(jsonPath("$[*].document").doesNotExist());

        MvcResult download = mockMvc.perform(get("/api/documents/" + documentId + "/download")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream"))
                .andReturn();
        String disposition = download.getResponse().getHeader("Content-Disposition");
        assertTrue(disposition.startsWith("attachment"), disposition);
        assertFalse(disposition.contains("/"), disposition);
        assertArrayEquals("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8),
                download.getResponse().getContentAsByteArray());
    }

    @Test
    void oversizedRequestBodiesAreRejected() throws Exception {
        RequestSizeLimitFilter filter = new RequestSizeLimitFilter(10);

        MockHttpServletRequest tooBig = new MockHttpServletRequest("POST", "/api/messages");
        tooBig.setContent(new byte[11]);
        MockHttpServletResponse rejected = new MockHttpServletResponse();
        MockFilterChain notCalled = new MockFilterChain();
        filter.doFilter(tooBig, rejected, notCalled);
        assertEquals(413, rejected.getStatus());
        assertNull(notCalled.getRequest(), "La requête trop grosse ne doit pas atteindre l'application");

        MockHttpServletRequest small = new MockHttpServletRequest("POST", "/api/messages");
        small.setContent(new byte[5]);
        MockFilterChain called = new MockFilterChain();
        filter.doFilter(small, new MockHttpServletResponse(), called);
        assertNotNull(called.getRequest());
    }

    // ---------- Outils ----------

    private String register(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").with(freshIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Matcher matcher = ACCESS_TOKEN.matcher(result.getResponse().getContentAsString());
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    /** Les rôles sont relus en base à chaque requête : le jeton devient admin dès le changement. */
    private String registerAdmin(String email) throws Exception {
        String token = register(email, "admin-password-1");
        User user = userRepository.findByEmail(email).orElseThrow();
        user.setRole(role("ADMIN"));
        userRepository.save(user);
        permissionService.replace(user, PermissionService.allPermissions());
        return token;
    }

    private Role role(String libelle) {
        return roleRepository.findByLibelleIgnoreCase(libelle).orElseGet(() -> {
            Role role = new Role();
            role.setLibelle(libelle);
            return roleRepository.save(role);
        });
    }

    private Status carStatus(String id) {
        return statusRepository.findById(id).orElseGet(() -> {
            Status status = new Status();
            status.setId(id);
            status.setLibelle(id);
            return statusRepository.save(status);
        });
    }

    private Car car(String statusId) {
        Brand brand = new Brand();
        brand.setLibelle("Toyota");
        Category category = new Category();
        category.setLibelle("Berline");
        FuelType fuelType = new FuelType();
        fuelType.setLibelle("Essence");

        Car car = new Car();
        car.setNameCar("Corolla");
        car.setModel("Corolla");
        car.setDateAdded(LocalDate.now());
        car.setPrice(new BigDecimal("1000"));
        car.setPurchasePrice(new BigDecimal("800"));
        car.setChassisNumber("CH-TEST-1");
        car.setBrand(brandRepository.save(brand));
        car.setCategory(categoryRepository.save(category));
        car.setFuelType(fuelTypeRepository.save(fuelType));
        car.setStatus(carStatus(statusId));
        return carRepository.save(car);
    }

    private Sale sale(BigDecimal price) throws Exception {
        String buyerEmail = "buyer-" + IP_COUNTER.incrementAndGet() + "@example.test";
        register(buyerEmail, "buyer-password-1");
        Sale sale = new Sale();
        sale.setId(String.format("SAL%03d", SALE_ID_COUNTER.getAndIncrement()));
        sale.setCar(car("ST001"));
        sale.setUser(userRepository.findByEmail(buyerEmail).orElseThrow());
        sale.setSellingPrice(price);
        sale.setDateOfSale(LocalDate.now());
        sale.setDueDate(LocalDate.now().plusDays(30));
        return saleRepository.save(sale);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static RequestPostProcessor freshIp() {
        int n = IP_COUNTER.getAndIncrement();
        return ip("10.0." + (n / 250) + "." + (n % 250 + 1));
    }

    private static RequestPostProcessor ip(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }
}
