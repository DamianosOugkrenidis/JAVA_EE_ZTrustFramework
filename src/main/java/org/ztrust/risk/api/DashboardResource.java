package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskAssessment;
import org.ztrust.risk.model.RiskSummary;

/** Server-rendered HTML dashboard at /dashboard (auto-refresh 10s). */
@Path("/dashboard")
@Produces(MediaType.TEXT_HTML)
public class DashboardResource {

    @Inject
    RiskEngine engine;

    @GET
    public Response dashboard() {
        RiskSummary s = engine.summarize(10);
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<!DOCTYPE html><html lang='el'><head><meta charset='utf-8'>")
          .append("<meta http-equiv='refresh' content='10'>")
          .append("<title>ZTrust Dashboard</title>")
          .append("<style>body{font-family:Calibri,'Segoe UI',sans-serif;background:#F1F5F9;color:#0F2A44;margin:0}")
          .append("header{background:#1F4E79;color:#fff;padding:14px 24px;font-size:20px;font-weight:700}")
          .append("main{max-width:1000px;margin:24px auto}.cards{display:flex;gap:14px}")
          .append(".card{background:#fff;border:1px solid #E2E8F0;border-radius:12px;padding:16px;flex:1}")
          .append(".k{font-size:12px;color:#64748B;text-transform:uppercase;letter-spacing:.6px}")
          .append(".v{font-size:30px;font-weight:700}.high{color:#B91C1C}")
          .append("table{width:100%;border-collapse:collapse;background:#fff;margin-top:14px}")
          .append("th,td{padding:8px 12px;border-bottom:1px solid #E2E8F0;text-align:left;font-size:13px}")
          .append("th{background:#F8FAFC;color:#64748B;text-transform:uppercase;font-size:11px}</style></head><body>")
          .append("<header>&#9670; ZTrust — Risk-Adaptive Dashboard (Java EE)</header><main>")
          .append("<div class='cards'>")
          .append(card("Workloads", String.valueOf(s.getTotal()), false))
          .append(card("HIGH", String.valueOf(s.getHigh()), true))
          .append(card("MEDIUM", String.valueOf(s.getMedium()), false))
          .append(card("LOW", String.valueOf(s.getLow()), false))
          .append("</div>")
          .append("<h2>Top risk</h2><table><tr><th>Principal</th><th>Score</th><th>Level</th><th>Quarantined</th></tr>");
        for (RiskAssessment a : s.getTopRisk()) {
            row(sb, a);
        }
        sb.append("</table><h2>Quarantine</h2><table><tr><th>Principal</th><th>Score</th><th>Until</th></tr>");
        for (RiskAssessment a : engine.quarantined(20)) {
            sb.append("<tr><td>").append(esc(a.getSpiffeId())).append("</td><td>").append(a.getScore())
              .append("</td><td>").append(esc(a.getQuarantinedUntil())).append("</td></tr>");
        }
        sb.append("</table></main></body></html>");
        return Response.ok(sb.toString()).build();
    }

    private static String card(String k, String v, boolean high) {
        return "<div class='card'><div class='k'>" + k + "</div><div class='v" + (high ? " high" : "") + "'>" + v + "</div></div>";
    }

    private static void row(StringBuilder sb, RiskAssessment a) {
        sb.append("<tr><td>").append(esc(a.getSpiffeId())).append("</td><td>").append(a.getScore())
          .append("</td><td>").append(a.getLevel()).append("</td><td>").append(a.isQuarantined() ? "yes" : "—")
          .append("</td></tr>");
    }

    private static String esc(String s) {
        if (s == null) {
            return "—";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
