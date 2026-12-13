package lt.carrisk.repository;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.domain.RiskLevel;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.tenant.TenantId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileEvaluationRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void savedEvaluation_isReadBackFromFileAfterRestart() {
        Path file = tempDir.resolve("evaluations.txt");
        TenantId tenant = new TenantId("kauno-auto");
        Car car = new Car("BMW", "E90", 2010, 315_000, 6_000.0, ServiceHistory.PARTIAL,
                List.of(new Defect(DefectCategory.BRAKES, DefectSeverity.MINOR)));
        RiskAssessment assessment = new RiskAssessment(10, RiskLevel.MEDIUM, List.of("Labai didelė rida", "Defektai"));

        CarEvaluation saved = new FileEvaluationRepository(file)
                .save(tenant, car, assessment, LocalDateTime.of(2026, 12, 5, 12, 0));

        FileEvaluationRepository afterRestart = new FileEvaluationRepository(file);
        List<CarEvaluation> loaded = afterRestart.findAll(tenant);

        assertEquals(1, loaded.size());
        assertEquals(saved, loaded.get(0));
    }
}
