package lt.carrisk.ui;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.service.CarEvaluationService;
import lt.carrisk.tenant.TenantRegistry;

import java.util.List;

public final class SampleDataLoader {

    private SampleDataLoader() {
    }

    public static void load(CarEvaluationService service) {
        service.evaluateAndSave(TenantRegistry.KAUNO_AUTO_PATIKRA.id(),
                new Car("Toyota", "Corolla", 2019, 120_000, 13_500.0, ServiceHistory.FULL, List.of()));
        service.evaluateAndSave(TenantRegistry.KAUNO_AUTO_PATIKRA.id(),
                new Car("Volkswagen", "Passat", 2012, 285_000, 5_200.0, ServiceHistory.NONE,
                        List.of(new Defect(DefectCategory.ENGINE, DefectSeverity.MODERATE),
                                new Defect(DefectCategory.ELECTRICS, DefectSeverity.MINOR))));

        service.evaluateAndSave(TenantRegistry.VILNIAUS_PIRKEJU_CENTRAS.id(),
                new Car("Audi", "A4", 2018, 200_000, 11_900.0, ServiceHistory.PARTIAL,
                        List.of(new Defect(DefectCategory.SUSPENSION, DefectSeverity.MODERATE))));
    }
}