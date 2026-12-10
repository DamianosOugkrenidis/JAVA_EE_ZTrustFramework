package org.ztrust.risk.api;

import java.util.LinkedHashMap;
import java.util.Map;

/** RFC7807-style problem detail (uniform API errors). */
public class ProblemDetail {

    private String type = "about:blank";
    private String title;
    private int status;
    private String detail;
    private Map<String, Object> extensions = new LinkedHashMap<>();

    public ProblemDetail() {
    }

    public static ProblemDetail of(int status, String title, String detail) {
        ProblemDetail p = new ProblemDetail();
        p.status = status;
        p.title = title;
        p.detail = detail;
        return p;
    }

    public ProblemDetail with(String key, Object value) {
        extensions.put(key, value);
        return this;
    }

    public String getType() { return type; }
    public String getTitle() { return title; }
    public int getStatus() { return status; }
    public String getDetail() { return detail; }
    public Map<String, Object> getExtensions() { return extensions; }
}
