package org.ztrust.risk.api;

import java.io.StringReader;

import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import org.ztrust.risk.model.RiskSignal;

/** Maps a raw Tetragon event (TracingPolicy JSON) to a risk signal (JSON-P). */
public final class TetragonMapper {

    private TetragonMapper() {
    }

    public static RiskSignal map(String json, String defaultPrincipal) {
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            JsonObject o = reader.readObject();

            JsonObject process = o.getJsonObject("process_kprobe");
            if (process == null) {
                process = o.getJsonObject("process_exec");
            }
            if (process == null) {
                process = o.getJsonObject("process");
            }

            String rule = o.getString("policy_name", "tetragon.event");
            String function = "";
            if (process != null) {
                function = firstNonBlank(
                        process.getString("function_name", ""),
                        process.getString("binary", ""),
                        process.getString("process", ""));
            }

            String principal = defaultPrincipal;
            String podNs = "";
            String podSa = "";
            JsonObject pod = o.getJsonObject("pod");
            if (pod == null && process != null) {
                pod = process.getJsonObject("pod");
            }
            if (pod != null) {
                podNs = pod.getString("namespace", "");
                JsonObject labels = pod.getJsonObject("pod_labels");
                if (labels != null) {
                    podSa = labels.getString("zt-spiffe", "");
                }
            }
            if (!podSa.isBlank()) {
                String ns = podNs.isBlank() ? "default" : podNs;
                principal = "cluster.local/ns/" + ns + "/sa/" + podSa;
            }

            String type = mapType(rule, function);
            int severity = mapSeverity(rule, function);

            RiskSignal signal = new RiskSignal(principal, type, severity, 1.0, "tetragon", 0);
            signal.setMessage(rule + " " + function);
            return signal;
        } catch (Exception e) {
            return null;
        }
    }

    static String mapType(String rule, String function) {
        String s = (rule + " " + function).toLowerCase();
        if (s.contains("priv") || s.contains("nsenter") || s.contains("cap") || s.contains("setuid")) {
            return "privilege_escalation";
        }
        if (s.contains("connect") || s.contains("lateral") || s.contains("socket")) {
            return "lateral_movement";
        }
        if (s.contains("credential") || s.contains("secret") || s.contains("token") || s.contains("passwd")) {
            return "credential_theft";
        }
        if (s.contains("scan") || s.contains("recon")) {
            return "recon_scan";
        }
        return "runtime_anomaly";
    }

    static int mapSeverity(String rule, String function) {
        String s = (rule + " " + function).toLowerCase();
        if (s.contains("priv") || s.contains("credential") || s.contains("nsenter")) {
            return 8;
        }
        if (s.contains("lateral") || s.contains("connect") || s.contains("scan")) {
            return 5;
        }
        return 3;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "";
    }
}
