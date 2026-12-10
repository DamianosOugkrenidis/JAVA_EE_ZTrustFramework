package org.ztrust.risk.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA entity for vulnerability findings. */
@Entity
@Table(name = "finding")
public class FindingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "spiffe_id", length = 512)
    private String spiffeId;

    @Column(length = 64)
    private String cve;

    @Column(length = 32)
    private String severity;

    @Column(name = "base_risk")
    private double baseRisk;

    public FindingEntity() {
    }

    public FindingEntity(String spiffeId, String cve, String severity, double baseRisk) {
        this.spiffeId = spiffeId;
        this.cve = cve;
        this.severity = severity;
        this.baseRisk = baseRisk;
    }

    public Long getId() { return id; }
    public String getSpiffeId() { return spiffeId; }
    public String getCve() { return cve; }
    public String getSeverity() { return severity; }
    public double getBaseRisk() { return baseRisk; }
}
