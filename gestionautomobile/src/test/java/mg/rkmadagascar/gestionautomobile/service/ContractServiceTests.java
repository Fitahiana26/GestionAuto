package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.entity.Brand;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.FuelType;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.Entreprise;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.PaymentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import mg.rkmadagascar.gestionautomobile.repository.EntrepriseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ContractServiceTests {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private EntrepriseRepository entrepriseRepository;

    @InjectMocks
    private ContractService contractService;

    @Test
    void generatesPdfWithSaleAndSellerDetails() {
        Entreprise entreprise = new Entreprise();
        entreprise.setName("Entreprise Test");
        Sale sale = createSale();

        when(entrepriseRepository.findById(EntrepriseService.ENTREPRISE_ID)).thenReturn(Optional.of(entreprise));
        when(saleRepository.findById("sale-1")).thenReturn(Optional.of(sale));
        when(paymentRepository.findBySaleIdOrderByDatePaymentAsc("sale-1")).thenReturn(List.of());
        when(documentRepository.findBySaleIdAndNameAndContentType(
                "sale-1", "contrat-vente-sale-1.pdf", "application/pdf"))
                .thenReturn(Optional.empty());
        when(documentRepository.save(org.mockito.ArgumentMatchers.any(Document.class)))
                .thenAnswer(invocation -> {
                    Document document = invocation.getArgument(0);
                    document.setId("contract-1");
                    return document;
                });

        var contract = contractService.generateForSale("sale-1");

        assertEquals("contract-1", contract.id());
        assertEquals("sale-1", contract.saleId());
        assertEquals("contrat-vente-sale-1.pdf", contract.name());
        verify(documentRepository).save(org.mockito.ArgumentMatchers.argThat(document ->
                document.getUser() == sale.getUser()
                        && new String(Base64.getDecoder().decode(document.getDocument()))
                        .startsWith("%PDF-")));
    }

    @Test
    void requiresEntrepriseBeforeGeneratingContract() {
        when(entrepriseRepository.findById(EntrepriseService.ENTREPRISE_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> contractService.generateForSale("sale-1"));

        assertEquals(409, exception.getStatusCode().value());
    }

    private Sale createSale() {
        User user = new User();
        user.setFirstName("Test");
        user.setName("Client");
        user.setEmail("client@example.test");

        Brand brand = new Brand();
        brand.setLibelle("Toyota");
        FuelType fuelType = new FuelType();
        fuelType.setLibelle("Essence");

        Car car = new Car();
        car.setBrand(brand);
        car.setModel("Corolla");
        car.setFuelType(fuelType);
        car.setPuissance("110 ch");
        car.setYears(2024);
        car.setRegistrationNumber("1234 TBA");
        car.setChassisNumber("CHASSIS001");

        Sale sale = new Sale();
        sale.setId("sale-1");
        sale.setUser(user);
        sale.setCar(car);
        sale.setDateOfSale(LocalDate.of(2026, 12, 1));
        return sale;
    }
}
