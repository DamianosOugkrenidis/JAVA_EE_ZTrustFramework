package org.ztrust.risk.api;

import java.time.Instant;

/** DTO for recording an authorization decision. */
public class DecisionDto {

    private String principal;
    private boolean allowed;
    private String level = "LOW";
    private String reason = "";
    private String at;

    public String getPrincipal() { return principal; }
    public void setPrincipal(String principal) { this.principal = principal; }

    public boolean isAllowed() { return allowed; }
    public void setAllowed(boolean allowed) { this.allowed = allowed; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getAt() { return at == null ? Instant.now().toString() : at; }
    public void setAt(String at) { this.at = at; }
}
