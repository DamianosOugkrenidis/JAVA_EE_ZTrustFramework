package org.ztrust.telecom;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public final class TelecomServer {
    private static final String WORKLOAD = "ztrust-telecom";
    private static final long STARTED_AT = System.currentTimeMillis();
    private static final List<String> NODES = new ArrayList<String>();
    private static final AtomicLong REQUESTS = new AtomicLong();
    private static final AtomicLong DENIED = new AtomicLong();
    private static final AtomicLong NODE_WRITES = new AtomicLong();

    private TelecomServer() {
    }

    public static void main(String[] args) throws IOException {
        int port = intEnv("ZT_REST_PORT", 5001);
        synchronized (NODES) {
            NODES.add("upf-1");
            NODES.add("amf-1");
            NODES.add("smf-1");
        }

        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/healthz", exchange -> json(exchange, 200, "{\"status\":\"ok\",\"workload\":\"ztrust-telecom\"}"));
        server.createContext("/ready", exchange -> json(exchange, 200, "{\"status\":\"ready\",\"workload\":\"ztrust-telecom\"}"));
        server.createContext("/api/nodes", TelecomServer::nodes);
        server.createContext("/api/secret", exchange -> {
            DENIED.incrementAndGet();
            json(exchange, 403, "{\"error\":\"forbidden\",\"reason\":\"path not present in the static allow-list\"}");
        });
        server.createContext("/api/whoami", TelecomServer::whoami);
        server.createContext("/metrics", TelecomServer::metrics);
        server.createContext("/", exchange -> json(exchange, 200, "{\"service\":\"ztrust-telecom\",\"endpoints\":[\"/api/nodes\",\"/api/whoami\",\"/api/secret\",\"/healthz\",\"/metrics\"]}"));
        server.setExecutor(Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors())));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
        server.start();
        System.out.println("[ztrust-telecom] listening on 0.0.0.0:" + port);
    }

    private static void nodes(HttpExchange exchange) throws IOException {
        REQUESTS.incrementAndGet();
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(method)) {
            String body;
            synchronized (NODES) {
                StringBuilder sb = new StringBuilder("{\"count\":").append(NODES.size()).append(",\"nodes\":[");
                for (int i = 0; i < NODES.size(); i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append('"').append(escape(NODES.get(i))).append('"');
                }
                body = sb.append("]}").toString();
            }
            json(exchange, 200, body);
            return;
        }
        if ("POST".equals(method)) {
            String id = queryParam(exchange.getRequestURI().getRawQuery(), "id");
            String reqBody = readBody(exchange.getRequestBody());
            if (id == null || id.isBlank()) {
                id = extractJsonString(reqBody, "id");
            }
            String node = id == null || id.isBlank() ? "node-" + (NODES.size() + 1) : id.trim();
            synchronized (NODES) {
                NODES.add(node);
            }
            NODE_WRITES.incrementAndGet();
            json(exchange, 200, "{\"added\":\"" + escape(node) + "\",\"count\":" + size() + "}");
            return;
        }
        exchange.getResponseHeaders().set("Allow", "GET, POST");
        json(exchange, 405, "{\"error\":\"method not allowed\"}");
    }

    private static void whoami(HttpExchange exchange) throws IOException {
        REQUESTS.incrementAndGet();
        Headers headers = exchange.getRequestHeaders();
        String body = "{\"workload\":\"ztrust-telecom\",\"principal\":\"" + escape(first(headers, "x-forwarded-client-cert"))
                + "\",\"risk_level\":\"" + escape(first(headers, "x-ztrust-risk-level"))
                + "\",\"risk_score\":\"" + escape(first(headers, "x-ztrust-risk-score"))
                + "\",\"identity_header\":\"" + escape(first(headers, "x-ztrust-identity"))
                + "\",\"request_id\":\"" + escape(first(headers, "x-request-id")) + "\"}";
        json(exchange, 200, body);
    }

    private static void metrics(HttpExchange exchange) throws IOException {
        String body = "# HELP ztrust_telecom_requests_total Business requests served.\n"
                + "# TYPE ztrust_telecom_requests_total counter\n"
                + "ztrust_telecom_requests_total " + REQUESTS.get() + "\n"
                + "# HELP ztrust_telecom_denied_total Requests rejected by the workload itself.\n"
                + "# TYPE ztrust_telecom_denied_total counter\n"
                + "ztrust_telecom_denied_total " + DENIED.get() + "\n"
                + "# HELP ztrust_telecom_node_writes_total Nodes created through POST.\n"
                + "# TYPE ztrust_telecom_node_writes_total counter\n"
                + "ztrust_telecom_node_writes_total " + NODE_WRITES.get() + "\n"
                + "# HELP ztrust_telecom_uptime_seconds Process uptime.\n"
                + "# TYPE ztrust_telecom_uptime_seconds gauge\n"
                + "ztrust_telecom_uptime_seconds " + (System.currentTimeMillis() - STARTED_AT) / 1000L + "\n"
                + "# HELP ztrust_telecom_nodes Current node count.\n"
                + "# TYPE ztrust_telecom_nodes gauge\n"
                + "ztrust_telecom_nodes " + size() + "\n";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; version=0.0.4; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static int size() {
        synchronized (NODES) {
            return NODES.size();
        }
    }

    private static String first(Headers headers, String name) {
        String value = headers.getFirst(name);
        return value == null ? "" : value;
    }

    private static String queryParam(String query, String key) {
        if (query == null || query.isBlank()) {
            return null;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            String name = eq < 0 ? pair : pair.substring(0, eq);
            if (!key.equals(name)) {
                continue;
            }
            return eq < 0 ? "" : pair.substring(eq + 1);
        }
        return null;
    }

    private static String extractJsonString(String json, String key) {
        if (json == null || json.isBlank()) {
            return null;
        }
        String needle = "\"" + key + "\"";
        int keyIdx = json.indexOf(needle);
        if (keyIdx < 0) {
            return null;
        }
        int colon = json.indexOf(':', keyIdx + needle.length());
        if (colon < 0) {
            return null;
        }
        int open = json.indexOf('"', colon + 1);
        if (open < 0) {
            return null;
        }
        int close = json.indexOf('"', open + 1);
        if (close < 0) {
            return null;
        }
        return json.substring(open + 1, close);
    }

    private static String readBody(InputStream in) throws IOException {
        byte[] bytes = in.readAllBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void json(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-ZTrust-Workload", WORKLOAD);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    private static int intEnv(String name, int fallback) {
        try {
            String value = System.getenv(name);
            return value == null || value.isBlank() ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
