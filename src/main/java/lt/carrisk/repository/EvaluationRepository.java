package lt.carrisk.repository;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.InspectionDetails;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.tenant.TenantId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EvaluationRepository {

    CarEvaluation save(TenantId tenant, Car car, RiskAssessment assessment, LocalDateTime createdAt);

    default CarEvaluation save(TenantId tenant, Car car, RiskAssessment assessment,
                               LocalDateTime createdAt, InspectionDetails details) {
        return save(tenant, car, assessment, createdAt);
    }

    List<CarEvaluation> findAll(TenantId tenant);

    Optional<CarEvaluation> findById(TenantId tenant, long id);

    boolean deleteById(TenantId tenant, long id);
}
