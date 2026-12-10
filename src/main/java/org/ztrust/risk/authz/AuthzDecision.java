package org.ztrust.risk.authz;

/** Result of an authorization evaluation. */
public class AuthzDecision {

    private boolean allowed;
    private String reason;
    private String sensitivity;
    private String level;
    private double score;

    public AuthzDecision() {
    }

    public AuthzDecision(boolean allowed, String reason, String sensitivity, String level, double score) {
        this.allowed = allowed;
        this.reason = reason;
        this.sensitivity = sensitivity;
        this.level = level;
        this.score = score;
    }

    public static AuthzDecision allow(String sensitivity, String level, double score) {
        return new AuthzDecision(true, "allowed", sensitivity, level, score);
    }

    public static AuthzDecision deny(String reason, String sensitivity, String level, double score) {
        return new AuthzDecision(false, reason, sensitivity, level, score);
    }

    public boolean isAllowed() { return allowed; }
    public String getReason() { return reason; }
    public String getSensitivity() { return sensitivity; }
    public String getLevel() { return level; }
    public double getScore() { return score; }
}
