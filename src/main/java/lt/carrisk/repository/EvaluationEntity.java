package lt.carrisk.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lt.carrisk.domain.RiskLevel;
import lt.carrisk.domain.ServiceHistory;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "evaluation")
public class EvaluationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String tenantId;

    private String make;
    private String model;
    private Integer manufactureYear;
    private Integer mileageKm;
    private Double priceEur;

    @Enumerated(EnumType.STRING)
    private ServiceHistory serviceHistory;

    private String defects;

    private int score;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    @Column(length = 2000)
    private String reasons;

    private LocalDateTime createdAt;

    @Column(length = 4000)
    private String recommendations;

    private String clientName;
    private String vehicleId;

    @Column(length = 2000)
    private String notes;

    private String inspectorName;
}
