package lt.carrisk.domain;

import lt.carrisk.tenant.TenantId;

import java.time.LocalDateTime;

public record CarEvaluation(
        long id,
        TenantId tenantId,
        Car car,
        RiskAssessment assessment,
        LocalDateTime createdAt
) {
}