import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * ZtrustCtl — CLI client for the ZTrust risk engine (parity with ZTrust.Ctl).
 *
 *   java ZtrustCtl signal --spiffe <id> --type <type> [--severity N] [--weight W]
 *   java ZtrustCtl risk --spiffe <id>
 *   java ZtrustCtl summary
 *   java ZtrustCtl quarantine [--clear <id>]
 *   java ZtrustCtl reset
 *
 * Base URL: env ZTRUST_URL (default http://localhost:8080).
 */
public final class ZtrustCtl {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("usage: ZtrustCtl <signal|risk|summary|quarantine|reset> [options]");
            return;
        }
        String base = System.getenv().getOrDefault("ZTRUST_URL", "http://localhost:8080");
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        String command = args[0].toLowerCase();

        switch (command) {
            case "signal" -> {
                String spiffe = opt(args, "--spiffe", "");
                String type = opt(args, "--type", "runtime_anomaly");
                int severity = Integer.parseInt(opt(args, "--severity", "5"));
                double weight = Double.parseDouble(opt(args, "--weight", "8"));
                String body = "{\"spiffeId\":\"" + spiffe + "\",\"type\":\"" + type + "\",\"severity\":" + severity
                        + ",\"weight\":" + weight + ",\"source\":\"ctl\"}";
                send(client, base + "/v1/signals", "POST", body);
            }
            case "risk" -> send(client, base + "/v1/risk?spiffe_id=" + enc(opt(args, "--spiffe", "")), "GET", null);
            case "summary" -> send(client, base + "/v1/risk/summary", "GET", null);
            case "quarantine" -> {
                String clear = opt(args, "--clear", null);
                if (clear != null) {
                    send(client, base + "/v1/quarantine?spiffe_id=" + enc(clear), "DELETE", null);
                } else {
                    send(client, base + "/v1/quarantine", "GET", null);
                }
            }
            case "reset" -> send(client, base + "/v1/admin/reset", "POST", "{}");
            default -> System.out.println("unknown command: " + command);
        }
    }

    private static void send(HttpClient client, String url, String method, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5));
        if ("POST".equals(method)) {
            builder.header("content-type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
        } else if ("DELETE".equals(method)) {
            builder.DELETE();
        } else {
            builder.GET();
        }
        var resp = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        System.out.println("HTTP " + resp.statusCode());
        System.out.println(resp.body());
    }

    private static String opt(String[] args, String name, String def) {
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals(name)) {
                return args[i + 1];
            }
        }
        return def;
    }

    private static String enc(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }
}
