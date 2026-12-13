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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class FileEvaluationRepository implements EvaluationRepository {

    private static final String SEPARATOR = ";";
    private static final String REASON_SEPARATOR = "|";
    private static final String DEFECT_SEPARATOR = ",";

    private final Path file;

    public FileEvaluationRepository(Path file) {
        this.file = file;
    }

    @Override
    public CarEvaluation save(TenantId tenant, Car car, RiskAssessment assessment, LocalDateTime createdAt) {
        long id = nextId();
        CarEvaluation evaluation = new CarEvaluation(id, tenant, car, assessment, createdAt);
        appendLine(toLine(evaluation));
        return evaluation;
    }

    @Override
    public List<CarEvaluation> findAll(TenantId tenant) {
        return readAll().stream()
                .filter(evaluation -> belongsTo(evaluation, tenant))
                .toList();
    }

    @Override
    public Optional<CarEvaluation> findById(TenantId tenant, long id) {
        return readAll().stream()
                .filter(evaluation -> evaluation.id() == id)
                .filter(evaluation -> belongsTo(evaluation, tenant))
                .findFirst();
    }

    @Override
    public boolean deleteById(TenantId tenant, long id) {
        if (findById(tenant, id).isEmpty()) {
            return false;
        }
        List<CarEvaluation> remaining = readAll();
        remaining.removeIf(evaluation -> evaluation.id() == id);
        writeAll(remaining);
        return true;
    }

    private static boolean belongsTo(CarEvaluation evaluation, TenantId tenant) {
        return evaluation.tenantId().equals(tenant);
    }

    private long nextId() {
        return readAll().stream()
                .mapToLong(CarEvaluation::id)
                .max()
                .orElse(0) + 1;
    }

    private List<CarEvaluation> readAll() {
        if (Files.notExists(file)) {
            return new ArrayList<>();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                    .filter(line -> !line.isBlank())
                    .map(FileEvaluationRepository::fromLine)
                    .collect(Collectors.toCollection(ArrayList::new));
        } catch (IOException e) {
            throw new UncheckedIOException("Nepavyko perskaityti failo " + file, e);
        }
    }

    private void appendLine(String line) {
        try {
            Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Nepavyko įrašyti į failą " + file, e);
        }
    }

    private void writeAll(List<CarEvaluation> evaluations) {
        List<String> lines = evaluations.stream()
                .map(FileEvaluationRepository::toLine)
                .toList();
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Nepavyko įrašyti į failą " + file, e);
        }
    }

    private static String toLine(CarEvaluation evaluation) {
        Car car = evaluation.car();
        RiskAssessment assessment = evaluation.assessment();
        return String.join(SEPARATOR,
                String.valueOf(evaluation.id()),
                evaluation.tenantId().value(),
                clean(car.make()),
                clean(car.model()),
                String.valueOf(car.year()),
                String.valueOf(car.mileageKm()),
                String.valueOf(car.priceEur()),
                car.serviceHistory().name(),
                defectsToText(car.defects()),
                String.valueOf(assessment.score()),
                assessment.level().name(),
                String.join(REASON_SEPARATOR, assessment.reasons()),
                evaluation.createdAt().toString());
    }

    private static CarEvaluation fromLine(String line) {
        String[] parts = line.split(SEPARATOR, -1);
        Car car = new Car(
                parts[2],
                parts[3],
                Integer.parseInt(parts[4]),
                Integer.parseInt(parts[5]),
                Double.parseDouble(parts[6]),
                ServiceHistory.valueOf(parts[7]),
                defectsFromText(parts[8]));
        RiskAssessment assessment = new RiskAssessment(
                Integer.parseInt(parts[9]),
                RiskLevel.valueOf(parts[10]),
                parts[11].isEmpty() ? List.of() : List.of(parts[11].split("\\|")));
        return new CarEvaluation(
                Long.parseLong(parts[0]),
                new TenantId(parts[1]),
                car,
                assessment,
                LocalDateTime.parse(parts[12]));
    }

    private static String defectsToText(List<Defect> defects) {
        return defects.stream()
                .map(defect -> defect.category().name() + ":" + defect.severity().name())
                .collect(Collectors.joining(DEFECT_SEPARATOR));
    }

    private static List<Defect> defectsFromText(String text) {
        if (text.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(text.split(DEFECT_SEPARATOR))
                .map(item -> item.split(":"))
                .map(pair -> new Defect(DefectCategory.valueOf(pair[0]), DefectSeverity.valueOf(pair[1])))
                .toList();
    }

    private static String clean(String text) {
        return text.replace(SEPARATOR, ",");
    }
}
