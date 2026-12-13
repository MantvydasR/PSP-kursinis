package lt.carrisk.auth;

import lt.carrisk.tenant.Organization;
import lt.carrisk.tenant.TenantId;

public record CurrentUser(String username, String fullName, Role role, TenantId tenantId, String organizationName) {

    public static CurrentUser of(AppUser user) {
        Organization organization = user.getOrganization();
        return new CurrentUser(
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                new TenantId(organization.getId()),
                organization.getName());
    }

    public void requireRole(Role requiredRole) {
        if (role != requiredRole) {
            throw new ForbiddenException("Šį veiksmą gali atlikti tik rolė " + requiredRole.label()
                    + ". Jūsų rolė: " + role.label());
        }
    }
}
