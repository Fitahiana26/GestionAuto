package mg.rkmadagascar.gestionautomobile.service;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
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

@ExtendWith(MockitoExtension.class)
class ExpenceServiceTests {

    @Mock
    private ExpenceRepository expenceRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private ExpenseCategoryRepository categoryRepository;

    @InjectMocks
    private ExpenceService expenceService;

    @Test
    void createsGeneralExpenseWithoutCar() {
        ExpenseCategory category = new ExpenseCategory();
        category.setId("category-1");
        when(categoryRepository.findById("category-1")).thenReturn(Optional.of(category));
        when(expenceRepository.save(any(Expence.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseRequest request = new ExpenseRequest(
                new BigDecimal("12500"),
                LocalDate.of(2026, 12, 4),
                "Frais administratifs",
                null,
                null,
                "category-1");

        Expence saved = expenceService.create(request);

        assertNull(saved.getCar());
        assertSame(category, saved.getExpenseCategory());
        verifyNoInteractions(carRepository);
    }
}
