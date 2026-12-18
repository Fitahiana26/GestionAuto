package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseImage;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseRequest;
import mg.rkmadagascar.gestionautomobile.entity.Expence;
import mg.rkmadagascar.gestionautomobile.entity.ExpenseCategory;
import mg.rkmadagascar.gestionautomobile.repository.CarRepository;
import mg.rkmadagascar.gestionautomobile.repository.ExpenceRepository;
import mg.rkmadagascar.gestionautomobile.repository.ExpenseCategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ExpenceServiceTests {

    private static final String PNG_BASE64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==";

    @Mock
    private ExpenceRepository expenceRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private ExpenseCategoryRepository categoryRepository;

    @InjectMocks
    private ExpenceService expenceService;

    private ExpenseCategory category() {
        ExpenseCategory category = new ExpenseCategory();
        category.setId("category-1");
        return category;
    }

    @Test
    void createsGeneralExpenseWithoutCar() {
        ExpenseCategory category = category();
        when(categoryRepository.findById("category-1")).thenReturn(Optional.of(category));
        when(expenceRepository.save(any(Expence.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseRequest request = new ExpenseRequest(
                new BigDecimal("12500"),
                LocalDate.of(2026, 12, 4),
                "Frais administratifs",
                null, // idCar
                "category-1", // idExpenseCategory
                null, // imageBase64
                null); // imageType

        Expence saved = expenceService.create(request);

        assertNull(saved.getCar());
        assertNull(saved.getImageBase64());
        assertSame(category, saved.getExpenseCategory());
        verifyNoInteractions(carRepository);
    }

    @Test
    void createsExpenseWithImage() {
        when(categoryRepository.findById("category-1")).thenReturn(Optional.of(category()));
        when(expenceRepository.save(any(Expence.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseRequest request = new ExpenseRequest(
                new BigDecimal("5000"),
                LocalDate.of(2026, 12, 18),
                "Test image",
                null,
                "category-1",
                PNG_BASE64,
                "image/png");

        Expence saved = expenceService.create(request);

        assertEquals(PNG_BASE64, saved.getImageBase64());
        assertEquals("image/png", saved.getImageType());
        assertTrue(saved.hasImage());
    }

    @Test
    void rejectsInvalidImageType() {
        when(categoryRepository.findById("category-1")).thenReturn(Optional.of(category()));

        ExpenseRequest request = new ExpenseRequest(
                new BigDecimal("5000"),
                LocalDate.of(2026, 12, 18),
                "Fichier non image",
                null,
                "category-1",
                PNG_BASE64,
                "application/pdf");

        assertThrows(ResponseStatusException.class, () -> expenceService.create(request));
        verify(expenceRepository, never()).save(any(Expence.class));
    }

    @Test
    void rejectsTooLargeImage() {
        when(categoryRepository.findById("category-1")).thenReturn(Optional.of(category()));

        ExpenseRequest request = new ExpenseRequest(
                new BigDecimal("5000"),
                LocalDate.of(2026, 12, 18),
                "Image trop lourde",
                null,
                "category-1",
                "A".repeat(3_000_001),
                "image/png");

        assertThrows(ResponseStatusException.class, () -> expenceService.create(request));
        verify(expenceRepository, never()).save(any(Expence.class));
    }

    @Test
    void updateKeepsExistingImageWhenNoneProvided() {
        Expence existing = new Expence();
        existing.setId("exp-1");
        existing.setImageBase64(PNG_BASE64);
        existing.setImageType("image/png");
        when(expenceRepository.findById("exp-1")).thenReturn(Optional.of(existing));
        when(expenceRepository.save(any(Expence.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Expence update = new Expence();
        update.setDescription("Nouvelle description");

        Expence saved = expenceService.update("exp-1", update);

        assertEquals("exp-1", saved.getId());
        assertEquals(PNG_BASE64, saved.getImageBase64());
        assertEquals("image/png", saved.getImageType());
    }

    @Test
    void getImageReturnsImageData() {
        Expence existing = new Expence();
        existing.setId("exp-1");
        existing.setImageBase64(PNG_BASE64);
        existing.setImageType("image/png");
        when(expenceRepository.findById("exp-1")).thenReturn(Optional.of(existing));

        ExpenseImage image = expenceService.getImage("exp-1");

        assertEquals("image/png", image.imageType());
        assertEquals(PNG_BASE64, image.imageBase64());
    }

    @Test
    void getImageThrowsWhenNoImage() {
        Expence existing = new Expence();
        existing.setId("exp-2");
        when(expenceRepository.findById("exp-2")).thenReturn(Optional.of(existing));

        assertThrows(ResponseStatusException.class, () -> expenceService.getImage("exp-2"));
    }
}