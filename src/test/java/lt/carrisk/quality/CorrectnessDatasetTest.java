package lt.carrisk.quality;

import lt.carrisk.domain.InvalidCarDataException;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.service.RiskAssessmentService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorrectnessDatasetTest {

    @Test
    void allDatasetCases_matchExpectedScoreAndLevel() {
        List<CorrectnessDataset.Case> cases = CorrectnessDataset.load();
        CorrectnessReport report = new CorrectnessReport("Rezultatų teisingumas – pagrindinis modulis");

        for (CorrectnessDataset.Case testCase : cases) {
            RiskAssessmentService engine =
                    RiskAssessmentService.forSettings(testCase.settings(), CorrectnessDataset.FIXED_CLOCK);
            try {
                RiskAssessment result = engine.assess(testCase.car());
                report.check(testCase, String.valueOf(result.score()), result.level().name());
            } catch (InvalidCarDataException e) {
                report.check(testCase, "-", CorrectnessDataset.ERROR);
            }
        }

        report.print("correctness-report-module.txt");
        assertTrue(cases.size() >= 60, "Duomenų rinkinyje turi būti bent 60 atvejų");
        assertEquals(List.of(), report.mismatches(), report.summary());
    }
}
