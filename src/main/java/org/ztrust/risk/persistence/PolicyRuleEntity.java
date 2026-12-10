package org.ztrust.risk.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA entity for the persisted static allow-list. */
@Entity
@Table(name = "policy_rule")
public class PolicyRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 512)
    private String principal;

    @Column(length = 256)
    private String methodsCsv;

    @Column(length = 512)
    private String prefixesCsv;

    public PolicyRuleEntity() {
    }

    public Long getId() { return id; }
    public String getPrincipal() { return principal; }
    public void setPrincipal(String principal) { this.principal = principal; }
    public String getMethodsCsv() { return methodsCsv; }
    public void setMethodsCsv(String methodsCsv) { this.methodsCsv = methodsCsv; }
    public String getPrefixesCsv() { return prefixesCsv; }
    public void setPrefixesCsv(String prefixesCsv) { this.prefixesCsv = prefixesCsv; }
}
