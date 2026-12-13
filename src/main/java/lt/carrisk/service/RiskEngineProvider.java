package lt.carrisk.service;

import lt.carrisk.tenant.TenantId;

@FunctionalInterface
public interface RiskEngineProvider {
    RiskAssessmentService forTenant(TenantId tenant);
}
