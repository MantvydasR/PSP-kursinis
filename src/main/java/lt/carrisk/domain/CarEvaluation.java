package lt.carrisk.domain;

import lt.carrisk.tenant.TenantId;

import java.time.LocalDateTime;

public record CarEvaluation(
        long id,
        TenantId tenantId,
        Car car,
        RiskAssessment assessment,
        LocalDateTime createdAt,
        InspectionDetails details
) {
    public CarEvaluation(long id, TenantId tenantId, Car car, RiskAssessment assessment, LocalDateTime createdAt) {
        this(id, tenantId, car, assessment, createdAt, InspectionDetails.EMPTY);
    }
}
