package lt.carrisk.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Organization {

    @Id
    private String id;
    private String name;

    private int highMileageKm;
    private int veryHighMileageKm;
    private int maxCarAgeYears;
    private int mediumRiskFrom;
    private int highRiskFrom;

    @Column(columnDefinition = "integer default 15000")
    private int expectedKmPerYear;
    @Column(columnDefinition = "integer default 50000")
    private int highKmPerYear;

    public Organization(String id, String name, TenantSettings settings) {
        this.id = id;
        this.name = name;
        applySettings(settings);
    }

    public TenantSettings toSettings() {
        return new TenantSettings(highMileageKm, veryHighMileageKm, maxCarAgeYears, mediumRiskFrom, highRiskFrom,
                expectedKmPerYear, highKmPerYear);
    }

    public void applySettings(TenantSettings settings) {
        this.highMileageKm = settings.highMileageKm();
        this.veryHighMileageKm = settings.veryHighMileageKm();
        this.maxCarAgeYears = settings.maxCarAgeYears();
        this.mediumRiskFrom = settings.mediumRiskFrom();
        this.highRiskFrom = settings.highRiskFrom();
        this.expectedKmPerYear = settings.expectedKmPerYear();
        this.highKmPerYear = settings.highKmPerYear();
    }
}
