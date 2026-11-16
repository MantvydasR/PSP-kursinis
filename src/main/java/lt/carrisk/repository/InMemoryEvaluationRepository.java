package lt.carrisk.repository;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.tenant.TenantId;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryEvaluationRepository implements EvaluationRepository {

    private final Map<Long, CarEvaluation> storage = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public CarEvaluation save(TenantId tenant, Car car, RiskAssessment assessment, LocalDateTime createdAt) {
        long id = nextId.getAndIncrement();
        CarEvaluation evaluation = new CarEvaluation(id, tenant, car, assessment, createdAt);
        storage.put(id, evaluation);
        return evaluation;
    }

    @Override
    public List<CarEvaluation> findAll(TenantId tenant) {
        return storage.values().stream()
                .filter(evaluation -> belongsTo(evaluation, tenant))
                .sorted(Comparator.comparingLong(CarEvaluation::id))
                .toList();
    }

    @Override
    public Optional<CarEvaluation> findById(TenantId tenant, long id) {
        return Optional.ofNullable(storage.get(id))
                .filter(evaluation -> belongsTo(evaluation, tenant));
    }

    @Override
    public boolean deleteById(TenantId tenant, long id) {
        return findById(tenant, id)
                .map(evaluation -> storage.remove(id) != null)
                .orElse(false);
    }

    private static boolean belongsTo(CarEvaluation evaluation, TenantId tenant) {
        return evaluation.tenantId().equals(tenant);
    }
}