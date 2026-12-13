package lt.carrisk.repository;

import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.DefectCategory;
import lt.carrisk.domain.DefectSeverity;
import lt.carrisk.domain.InspectionDetails;
import lt.carrisk.domain.RiskAssessment;
import lt.carrisk.tenant.TenantId;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class DatabaseEvaluationRepository implements EvaluationRepository {

    private static final String DEFECT_SEPARATOR = ",";
    private static final String LINE_SEPARATOR = "\n";

    private final EvaluationEntityRepository jpa;

    public DatabaseEvaluationRepository(EvaluationEntityRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public CarEvaluation save(TenantId tenant, Car car, RiskAssessment assessment, LocalDateTime createdAt) {
        return save(tenant, car, assessment, createdAt, InspectionDetails.EMPTY);
    }

    @Override
    public CarEvaluation save(TenantId tenant, Car car, RiskAssessment assessment,
                              LocalDateTime createdAt, InspectionDetails details) {
        EvaluationEntity entity = new EvaluationEntity();
        entity.setTenantId(tenant.value());
        entity.setMake(car.make());
        entity.setModel(car.model());
        entity.setManufactureYear(car.year());
        entity.setMileageKm(car.mileageKm());
        entity.setPriceEur(car.priceEur());
        entity.setServiceHistory(car.serviceHistory());
        entity.setDefects(defectsToText(car.defects()));
        entity.setScore(assessment.score());
        entity.setRiskLevel(assessment.level());
        entity.setReasons(joinLines(assessment.reasons()));
        entity.setRecommendations(joinLines(assessment.recommendations()));
        entity.setCreatedAt(createdAt);
        entity.setClientName(details.clientName());
        entity.setVehicleId(details.vehicleId());
        entity.setNotes(details.notes());
        entity.setInspectorName(details.inspectorName());
        return toDomain(jpa.save(entity));
    }

    @Override
    public List<CarEvaluation> findAll(TenantId tenant) {
        return jpa.findByTenantIdOrderByIdAsc(tenant.value()).stream()
                .map(DatabaseEvaluationRepository::toDomain)
                .toList();
    }

    @Override
    public Optional<CarEvaluation> findById(TenantId tenant, long id) {
        return jpa.findByIdAndTenantId(id, tenant.value())
                .map(DatabaseEvaluationRepository::toDomain);
    }

    @Override
    public boolean deleteById(TenantId tenant, long id) {
        Optional<EvaluationEntity> entity = jpa.findByIdAndTenantId(id, tenant.value());
        if (entity.isEmpty()) {
            return false;
        }
        jpa.delete(entity.get());
        return true;
    }

    private static CarEvaluation toDomain(EvaluationEntity entity) {
        Car car = new Car(
                entity.getMake(),
                entity.getModel(),
                entity.getManufactureYear(),
                entity.getMileageKm(),
                entity.getPriceEur(),
                entity.getServiceHistory(),
                defectsFromText(entity.getDefects()));
        RiskAssessment assessment = new RiskAssessment(entity.getScore(), entity.getRiskLevel(),
                splitLines(entity.getReasons()), splitLines(entity.getRecommendations()));
        InspectionDetails details = new InspectionDetails(entity.getClientName(), entity.getVehicleId(),
                entity.getNotes(), entity.getInspectorName());
        return new CarEvaluation(entity.getId(), new TenantId(entity.getTenantId()), car, assessment,
                entity.getCreatedAt(), details);
    }

    private static String joinLines(List<String> lines) {
        return String.join(LINE_SEPARATOR, lines);
    }

    private static List<String> splitLines(String text) {
        return text == null || text.isEmpty() ? List.of() : List.of(text.split(LINE_SEPARATOR));
    }

    private static String defectsToText(List<Defect> defects) {
        return defects.stream()
                .map(defect -> defect.category().name() + ":" + defect.severity().name())
                .collect(Collectors.joining(DEFECT_SEPARATOR));
    }

    private static List<Defect> defectsFromText(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(text.split(DEFECT_SEPARATOR))
                .map(item -> item.split(":"))
                .map(pair -> new Defect(DefectCategory.valueOf(pair[0]), DefectSeverity.valueOf(pair[1])))
                .toList();
    }
}
