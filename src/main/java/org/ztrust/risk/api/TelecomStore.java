package org.ztrust.risk.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.ApplicationScoped;

/** In-memory telecom domain store (parity with the .NET ZTrustTelecom REST surface). */
@ApplicationScoped
public class TelecomStore {

    private final Map<String, Map<String, Object>> nodes = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> slices = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> calls = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> messages = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> diameterPeers = new ConcurrentHashMap<>();

    public TelecomStore() {
        nodes.put("amf-1", entry("id", "amf-1", "type", "AMF", "status", "UP"));
        nodes.put("smf-1", entry("id", "smf-1", "type", "SMF", "status", "UP"));
        nodes.put("upf-1", entry("id", "upf-1", "type", "UPF", "status", "UP"));

        slices.put("embb", entry("id", "embb", "sst", 1, "status", "ACTIVE"));
        slices.put("urllc", entry("id", "urllc", "sst", 2, "status", "ACTIVE"));

        diameterPeers.put("hss-1", entry("id", "hss-1", "realm", "example.org", "status", "OPEN"));
    }

    private static Map<String, Object> entry(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    public List<Map<String, Object>> nodes() { return List.copyOf(nodes.values()); }
    public List<Map<String, Object>> slices() { return List.copyOf(slices.values()); }
    public List<Map<String, Object>> calls() { return List.copyOf(calls.values()); }
    public List<Map<String, Object>> messages() { return List.copyOf(messages.values()); }
    public List<Map<String, Object>> diameterPeers() { return List.copyOf(diameterPeers.values()); }

    public Map<String, Object> addNode(String id, String type) {
        Map<String, Object> node = entry("id", id, "type", type, "status", "UP");
        nodes.put(id, node);
        return node;
    }

    public Map<String, Object> startCall(String from, String to) {
        String id = "call-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> call = entry("id", id, "from", from, "to", to, "state", "ACTIVE");
        calls.put(id, call);
        return call;
    }

    public Map<String, Object> sendMessage(String topic, String payload) {
        String id = "msg-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> message = entry("id", id, "topic", topic, "payload", payload, "state", "QUEUED");
        messages.put(id, message);
        return message;
    }

    public int activeCalls() { return calls.size(); }
    public int messagesCount() { return messages.size(); }
    public int nodesCount() { return nodes.size(); }
}
