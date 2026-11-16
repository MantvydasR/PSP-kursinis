package lt.carrisk.tenant;

import java.util.List;

public final class TenantRegistry {

    public static final Tenant KAUNO_AUTO_PATIKRA =
            new Tenant(new TenantId("kauno-auto"), "Kauno auto patikra");
    public static final Tenant VILNIAUS_PIRKEJU_CENTRAS =
            new Tenant(new TenantId("vilniaus-centras"), "Vilniaus pirkėjų centras");

    private TenantRegistry() {
    }

    public static List<Tenant> all() {
        return List.of(KAUNO_AUTO_PATIKRA, VILNIAUS_PIRKEJU_CENTRAS);
    }
}