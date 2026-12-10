package org.ztrust.risk.authz;

/** Request/response for the policy decision API. */
public class AuthzRequest {

    private String principal;
    private String xfcc;
    private String method = "GET";
    private String path = "/";
    private String level = "LOW";
    private double score;

    public String getPrincipal() { return principal; }
    public void setPrincipal(String principal) { this.principal = principal; }

    public String getXfcc() { return xfcc; }
    public void setXfcc(String xfcc) { this.xfcc = xfcc; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
}
