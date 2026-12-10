package org.ztrust.risk.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA entity for persisted authorization decisions. */
@Entity
@Table(name = "decision_log")
public class DecisionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 512)
    private String principal;

    private boolean allowed;

    @Column(length = 16)
    private String level;

    @Column(length = 512)
    private String reason;

    @Column(name = "at_ts", length = 64)
    private String at;

    public DecisionEntity() {
    }

    public DecisionEntity(String principal, boolean allowed, String level, String reason, String at) {
        this.principal = principal;
        this.allowed = allowed;
        this.level = level;
        this.reason = reason;
        this.at = at;
    }

    public Long getId() { return id; }
    public String getPrincipal() { return principal; }
    public boolean isAllowed() { return allowed; }
    public String getLevel() { return level; }
    public String getReason() { return reason; }
    public String getAt() { return at; }
}
