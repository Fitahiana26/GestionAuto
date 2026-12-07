package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.entity.Car;
import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.entity.Sale;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.repository.DocumentRepository;
import mg.rkmadagascar.gestionautomobile.repository.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTests {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private mg.rkmadagascar.gestionautomobile.repository.PaymentRepository paymentRepository;

    @Mock
    private mg.rkmadagascar.gestionautomobile.repository.EntrepriseRepository entrepriseRepository;

    @InjectMocks
    private InvoiceService invoiceService;

    @Test
    void generatesPdfAndPersistsItAsSaleDocument() throws Exception {
        Sale sale = createSale();
        when(saleRepository.findById("sale-1")).thenReturn(Optional.of(sale));
        when(entrepriseRepository.findById("ENT001")).thenReturn(Optional.of(createEntreprise()));
        when(documentRepository.findBySaleIdAndNameAndContentType(
                "sale-1", "facture-sale-1.pdf", "application/pdf"))
                .thenReturn(Optional.empty());
        when(documentRepository.save(org.mockito.ArgumentMatchers.any(Document.class)))
                .thenAnswer(invocation -> {
                    Document document = invocation.getArgument(0);
                    document.setId("invoice-1");
                    return document;
                });

        var invoice = invoiceService.generateForSale("sale-1");

        assertEquals("invoice-1", invoice.id());
        assertEquals("sale-1", invoice.saleId());
        assertEquals("facture-sale-1.pdf", invoice.name());
        assertEquals("application/pdf", invoice.contentType());
        verify(documentRepository).save(org.mockito.ArgumentMatchers.argThat(document ->
                document.getDocument() != null
                        && document.getUser() == sale.getUser()
                        && new String(Base64.getDecoder().decode(document.getDocument()))
                                .startsWith("%PDF-")));
    }

    @Test
    void regeneratesTheExistingInvoiceInsteadOfCreatingADuplicate() {
        Sale sale = createSale();
        Document existing = new Document();
        existing.setId("invoice-1");
        existing.setSale(sale);
        existing.setName("facture-sale-1.pdf");
        existing.setContentType("application/pdf");
        when(saleRepository.findById("sale-1")).thenReturn(Optional.of(sale));
        when(entrepriseRepository.findById("ENT001")).thenReturn(Optional.of(createEntreprise()));
        when(documentRepository.findBySaleIdAndNameAndContentType(
                "sale-1", "facture-sale-1.pdf", "application/pdf"))
                .thenReturn(Optional.of(existing));
        when(documentRepository.save(org.mockito.ArgumentMatchers.any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var invoice = invoiceService.generateForSale("sale-1");

        assertEquals("invoice-1", invoice.id());
        verify(documentRepository).save(existing);
    }

    @Test
    void reportsMissingSaleWhenGeneratingInvoice() {
        when(saleRepository.findById("missing")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> invoiceService.generateForSale("missing"));

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void downloadsStoredPdfBytes() {
        Document invoice = new Document();
        invoice.setId("invoice-1");
        invoice.setName("facture-sale-1.pdf");
        invoice.setContentType("application/pdf");
        byte[] pdf = "%PDF-test".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        invoice.setDocument(Base64.getEncoder().encodeToString(pdf));
        when(documentRepository.findById("invoice-1")).thenReturn(Optional.of(invoice));

        assertArrayEquals(pdf, invoiceService.download("invoice-1"));
    }

    private mg.rkmadagascar.gestionautomobile.entity.Entreprise createEntreprise() {
        var entreprise = new mg.rkmadagascar.gestionautomobile.entity.Entreprise();
        entreprise.setId("ENT001");
        entreprise.setName("Auto Test");
        return entreprise;
    }

    private Sale createSale() {
        User user = new User();
        user.setFirstName("Test");
        user.setName("Client");
        user.setEmail("client@example.test");

        Car car = new Car();
        car.setNameCar("Model");
        car.setYears(2024);

        Sale sale = new Sale();
        sale.setId("sale-1");
        sale.setUser(user);
        sale.setCar(car);
        sale.setDateOfSale(LocalDate.of(2026, 12, 1));
        sale.setDueDate(LocalDate.of(2027, 1, 1));
        sale.setSellingPrice(new BigDecimal("1000000"));
        sale.setRemainingAmount(BigDecimal.ZERO);
        return sale;
    }
}
