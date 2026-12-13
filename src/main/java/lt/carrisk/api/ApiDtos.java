package lt.carrisk.api;

import lt.carrisk.auth.CurrentUser;
import lt.carrisk.domain.Car;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.domain.Defect;
import lt.carrisk.domain.InspectionDetails;
import lt.carrisk.domain.ServiceHistory;
import lt.carrisk.tenant.TenantSettings;

import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record LoginRequest(String username, String password) {
    }

    public record UserInfo(String username, String fullName, String role, String roleLabel,
                           String organizationId, String organizationName) {
        public static UserInfo from(CurrentUser user) {
            return new UserInfo(user.username(), user.fullName(), user.role().name(), user.role().label(),
                    user.tenantId().value(), user.organizationName());
        }
    }

    public record LoginResponse(String token, LocalDateTime expiresAt, UserInfo user, String servedBy) {
    }

    public record MeResponse(UserInfo user, String servedBy) {
    }

    public record EvaluationRequest(
            String make,
            String model,
            Integer year,
            Integer mileageKm,
            Double priceEur,
            ServiceHistory serviceHistory,
            List<Defect> defects,
            String clientName,
            String vehicleId,
            String notes
    ) {
        public Car toCar() {
            return new Car(make, model, year, mileageKm, priceEur, serviceHistory, defects);
        }

        public InspectionDetails toDetails(CurrentUser inspector) {
            return new InspectionDetails(clientName, vehicleId, notes, inspector.fullName());
        }
    }

    public record DefectView(String category, String categoryLabel, String severity, String severityLabel, int points) {
        public static DefectView from(Defect defect) {
            return new DefectView(defect.category().name(), defect.category().label(),
                    defect.severity().name(), defect.severity().label(), defect.riskPoints());
        }
    }

    public record EvaluationResponse(
            long id,
            String organizationId,
            String make,
            String model,
            Integer year,
            Integer mileageKm,
            Double priceEur,
            String serviceHistory,
            String serviceHistoryLabel,
            List<DefectView> defects,
            int score,
            String riskLevel,
            String riskLevelLabel,
            List<String> reasons,
            List<String> recommendations,
            String clientName,
            String vehicleId,
            String notes,
            String inspectorName,
            LocalDateTime createdAt
    ) {
        public static EvaluationResponse from(CarEvaluation evaluation) {
            Car car = evaluation.car();
            return new EvaluationResponse(
                    evaluation.id(),
                    evaluation.tenantId().value(),
                    car.make(),
                    car.model(),
                    car.year(),
                    car.mileageKm(),
                    car.priceEur(),
                    car.serviceHistory().name(),
                    car.serviceHistory().label(),
                    car.defects().stream().map(DefectView::from).toList(),
                    evaluation.assessment().score(),
                    evaluation.assessment().level().name(),
                    evaluation.assessment().level().label(),
                    evaluation.assessment().reasons(),
                    evaluation.assessment().recommendations(),
                    evaluation.details().clientName(),
                    evaluation.details().vehicleId(),
                    evaluation.details().notes(),
                    evaluation.details().inspectorName(),
                    evaluation.createdAt());
        }
    }

    public record SettingsResponse(String organizationId, String organizationName,
                                   TenantSettings settings, TenantSettings defaults) {
    }

    public record ApiError(String error, List<String> details) {
    }
}
