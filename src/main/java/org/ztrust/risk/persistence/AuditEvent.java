package org.ztrust.risk.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA entity for persisted audit events. */
@Entity
@Table(name = "audit_event")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 32)
    private String kind;

    @Column(name = "spiffe_id", length = 512)
    private String spiffeId;

    @Column(length = 1024)
    private String detail;

    @Column(name = "at_ts", length = 64)
    private String at;

    public AuditEvent() {
    }

    public AuditEvent(String kind, String spiffeId, String detail, String at) {
        this.kind = kind;
        this.spiffeId = spiffeId;
        this.detail = detail;
        this.at = at;
    }

    public Long getId() { return id; }
    public String getKind() { return kind; }
    public String getSpiffeId() { return spiffeId; }
    public String getDetail() { return detail; }
    public String getAt() { return at; }
}
