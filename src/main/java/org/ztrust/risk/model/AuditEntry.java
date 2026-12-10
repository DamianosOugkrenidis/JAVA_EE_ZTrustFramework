package org.ztrust.risk.model;

/** Audit trail entry (what changed the risk model, and when). */
public class AuditEntry {

    private String kind;
    private String spiffeId;
    private String detail;
    private RiskLevel level;
    private double score;
    private String at;

    public AuditEntry() {
    }

    public AuditEntry(String kind, String spiffeId, String detail, RiskLevel level, double score, String at) {
        this.kind = kind;
        this.spiffeId = spiffeId;
        this.detail = detail;
        this.level = level;
        this.score = score;
        this.at = at;
    }

    public String getKind() { return kind; }
    public String getSpiffeId() { return spiffeId; }
    public String getDetail() { return detail; }
    public RiskLevel getLevel() { return level; }
    public double getScore() { return score; }
    public String getAt() { return at; }
}
