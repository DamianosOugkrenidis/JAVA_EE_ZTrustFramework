package org.ztrust.risk.api;

import java.io.StringReader;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import org.ztrust.risk.model.RiskSignal;

/** Maps a raw Falco JSON event to a risk signal (JSON-P, no extra deps). */
public final class FalcoMapper {

    private FalcoMapper() {
    }

    public static RiskSignal map(String json, String defaultPrincipal) {
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            JsonObject o = reader.readObject();
            String priority = o.getString("priority", "Debug");
            String rule = o.getString("rule", "falco.event");
            int severity = mapPriority(priority);
            String type = mapType(rule, o);

            String principal = defaultPrincipal;
            JsonObject fields = o.getJsonObject("output_fields");
            if (fields != null) {
                String explicit = fields.getString("zt.spiffe_id", "");
                if (explicit.isBlank()) {
                    explicit = fields.getString("zt.spiffe-id", "");
                }
                if (!explicit.isBlank()) {
                    principal = explicit;
                } else {
                    String sa = fields.getString("k8s.pod.label.zt-spiffe", "");
                    if (sa.isBlank()) {
                        sa = fields.getString("k8s.pod.label[zt-spiffe]", "");
                    }
                    String ns = fields.getString("k8s.ns.name", "default");
                    if (!sa.isBlank()) {
                        principal = "cluster.local/ns/" + ns + "/sa/" + sa;
                    }
                }
            }

            RiskSignal signal = new RiskSignal(principal, type, severity, 1.0, "falco", 0);
            signal.setMessage(o.getString("output", rule));
            return signal;
        } catch (Exception e) {
            return null;
        }
    }

    static int mapPriority(String priority) {
        return switch (priority.toLowerCase()) {
            case "emergency" -> 10;
            case "alert" -> 9;
            case "critical" -> 8;
            case "error" -> 7;
            case "warning" -> 5;
            case "notice" -> 3;
            case "informational" -> 2;
            default -> 1;
        };
    }

    static String mapType(String rule, JsonObject o) {
        var tags = o.getJsonArray("tags");
        if (tags != null) {
            for (var t : tags) {
                String tag = t.toString().replace("\"", "");
                if (tag.startsWith("zt.")) {
                    return tag.substring(3);
                }
            }
        }
        String r = rule.toLowerCase();
        if (r.contains("privesc") || r.contains("privilege")) {
            return "privilege_escalation";
        }
        if (r.contains("lateral") || r.contains("scan")) {
            return "lateral_movement";
        }
        if (r.contains("credential") || r.contains("secret") || r.contains("token")) {
            return "credential_theft";
        }
        return "runtime_anomaly";
    }
}
