package mg.rkmadagascar.gestionautomobile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import mg.rkmadagascar.gestionautomobile.entity.Role;
import mg.rkmadagascar.gestionautomobile.repository.RoleRepository;
import mg.rkmadagascar.gestionautomobile.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class JwtSecurityIntegrationTests {

    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    void catalogIsPublicButUserManagementRequiresAdministrator() throws Exception {
        mockMvc.perform(get("/api/cars"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocumentationIsReachableWhileApiStaysProtected() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Gestion Automobile API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/payments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationIssuesJwtButClientCannotManageUsers() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Client Test","email":"client@example.test","password":"test-password-123","address":"12 rue de l'Indépendance"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.address").value("12 rue de l'Indépendance"))
                .andExpect(jsonPath("$.user.role.libelle").value("CLIENT"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn();

        Matcher tokenMatcher = ACCESS_TOKEN.matcher(result.getResponse().getContentAsString());
        assertTrue(tokenMatcher.find(), "La réponse d'inscription doit contenir le JWT");
        String token = tokenMatcher.group(1);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("12 rue de l'Indépendance"));

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // Un client ne voit que ses propres réservations, jamais les listes globales
        mockMvc.perform(get("/api/reservations").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reservations/non-confirmees").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reservations/confirmees").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reservations/confirmees/sans-paiement").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/administrators")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Unauthorized Admin","email":"unauthorized-admin@example.test","password":"test-password-123"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdministratorCanCreateAdministrator() throws Exception {
        mockMvc.perform(post("/api/admin/administrators")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Unauthorized Admin","email":"unauthorized-admin@example.test","password":"test-password-123"}
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Initial Admin","email":"initial-admin@example.test","password":"test-password-123"}
                                """))
                .andExpect(status().isCreated());

        var initialAdmin = userRepository.findByEmail("initial-admin@example.test").orElseThrow();
        Role adminRole = roleRepository.findByLibelleIgnoreCase("SUPER_ADMIN").orElseGet(() -> {
            Role role = new Role();
            role.setLibelle("SUPER_ADMIN");
            return roleRepository.save(role);
        });
        initialAdmin.setRole(adminRole);
        userRepository.save(initialAdmin);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"initial-admin@example.test","password":"test-password-123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        Matcher tokenMatcher = ACCESS_TOKEN.matcher(loginResult.getResponse().getContentAsString());
        assertTrue(tokenMatcher.find(), "La réponse de connexion doit contenir le JWT");

        mockMvc.perform(get("/api/reservations/non-confirmees")
                        .header("Authorization", "Bearer " + tokenMatcher.group(1)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reservations/confirmees")
                        .header("Authorization", "Bearer " + tokenMatcher.group(1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/administrators")
                        .header("Authorization", "Bearer " + tokenMatcher.group(1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Created Admin","email":"created-admin@example.test","password":"another-password-123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("created-admin@example.test"))
                .andExpect(jsonPath("$.role.libelle").value("ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
