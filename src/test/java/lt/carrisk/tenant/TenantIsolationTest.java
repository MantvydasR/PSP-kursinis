package lt.carrisk.tenant;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.repository.FileEvaluationRepository;
import lt.carrisk.rules.DefectRule;
import lt.carrisk.rules.MileageRule;
import lt.carrisk.rules.ServiceHistoryRule;
import lt.carrisk.service.CarDataValidator;
import lt.carrisk.service.CarEvaluationService;
import lt.carrisk.service.EvaluationNotFoundException;
import lt.carrisk.service.RiskAssessmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenantIsolationTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    private static final TenantId TENANT_A = new TenantId("tenant-a");
    private static final TenantId TENANT_B = new TenantId("tenant-b");

    @TempDir
    Path tempDir;

    private CarEvaluationService service;
    private CarEvaluation evaluationOfA;

    @BeforeEach
    void setUp() {
        RiskAssessmentService assessmentService = new RiskAssessmentService(
                new CarDataValidator(FIXED_CLOCK),
                List.of(new MileageRule(), new ServiceHistoryRule(), new DefectRule()));
        service = new CarEvaluationService(assessmentService,
                new FileEvaluationRepository(tempDir.resolve("evaluations.txt")), FIXED_CLOCK);

        evaluationOfA = service.evaluateAndSave(TENANT_A,
                new Car("Toyota", "Corolla", 2019, 120_000, 13_500.0, ServiceHistory.FULL, List.of()));
    }

    @Test
    void tenantB_cannotReadOrDeleteEvaluationOfTenantA() {
        long idOfA = evaluationOfA.id();

        assertEquals(List.of(), service.listEvaluations(TENANT_B));
        assertThrows(EvaluationNotFoundException.class, () -> service.getEvaluation(TENANT_B, idOfA));

        assertThrows(EvaluationNotFoundException.class, () -> service.deleteEvaluation(TENANT_B, idOfA));

        assertDoesNotThrow(() -> service.getEvaluation(TENANT_A, idOfA));
        assertEquals(1, service.listEvaluations(TENANT_A).size());
    }
}
