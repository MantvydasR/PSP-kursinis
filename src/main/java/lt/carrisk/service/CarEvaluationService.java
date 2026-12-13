package lt.carrisk.service;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.InspectionDetails;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.repository.EvaluationRepository;
import lt.carrisk.tenant.TenantId;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

public class CarEvaluationService {

    private final RiskEngineProvider engineProvider;
    private final EvaluationRepository repository;
    private final Clock clock;

    public CarEvaluationService(RiskAssessmentService assessmentService,
                                EvaluationRepository repository,
                                Clock clock) {
        this(tenant -> assessmentService, repository, clock);
    }

    public CarEvaluationService(RiskEngineProvider engineProvider,
                                EvaluationRepository repository,
                                Clock clock) {
        this.engineProvider = engineProvider;
        this.repository = repository;
        this.clock = clock;
    }

    public CarEvaluation evaluateAndSave(TenantId tenant, Car car) {
        return evaluateAndSave(tenant, car, InspectionDetails.EMPTY);
    }

    public CarEvaluation evaluateAndSave(TenantId tenant, Car car, InspectionDetails details) {
        RiskAssessment assessment = engineProvider.forTenant(tenant).assess(car);
        return repository.save(tenant, car, assessment, LocalDateTime.now(clock), details);
    }

    public List<CarEvaluation> listEvaluations(TenantId tenant) {
        return repository.findAll(tenant);
    }

    public CarEvaluation getEvaluation(TenantId tenant, long id) {
        return repository.findById(tenant, id)
                .orElseThrow(() -> new EvaluationNotFoundException(id));
    }

    public void deleteEvaluation(TenantId tenant, long id) {
        if (!repository.deleteById(tenant, id)) {
            throw new EvaluationNotFoundException(id);
        }
    }
}
