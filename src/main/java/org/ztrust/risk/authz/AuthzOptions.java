package org.ztrust.risk.authz;

import java.util.LinkedHashMap;
import java.util.Map;

/** Sensitivity profile mapping for the PDP (path prefix -> profile). */
public class AuthzOptions {

    public Map<String, String> sensitivity = new LinkedHashMap<>();

    public AuthzOptions() {
        sensitivity.put("/api/admin", "sensitive");
        sensitivity.put("/admin", "sensitive");
    }
}
