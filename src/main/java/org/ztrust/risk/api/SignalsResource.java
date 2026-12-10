package org.ztrust.risk.api;

import java.util.List;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskSignal;
import org.ztrust.risk.model.VulnerabilityFinding;

/** Signal and vulnerability ingestion (validated, audited, rate-limited). */
@Path("/v1")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Audited
public class SignalsResource {

    @Inject
    RiskEngine engine;

    @Inject
    AuditService audit;

    @POST
    @Path("/signals")
    public Response addSignal(@Valid RiskSignal signal) {
        var assessment = engine.addSignal(signal);
        audit.record("signal", signal.getSpiffeId(), signal.getType());
        return Response.ok(assessment).build();
    }

    @POST
    @Path("/signals/batch")
    public Response addBatch(List<RiskSignal> signals) {
        var results = signals.stream().map(engine::addSignal).toList();
        return Response.ok(results).build();
    }

    @POST
    @Path("/signals/falco")
    @Consumes(MediaType.WILDCARD)
    public Response falco(String body) {
        RiskSignal signal = FalcoMapper.map(body, "cluster.local/ns/default/sa/unknown");
        if (signal == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "could not map Falco event")).build();
        }
        var assessment = engine.addSignal(signal);
        audit.record("falco", signal.getSpiffeId(), signal.getType());
        return Response.ok(assessment).build();
    }

    @POST
    @Path("/signals/tetragon")
    @Consumes(MediaType.WILDCARD)
    public Response tetragon(String body) {
        RiskSignal signal = TetragonMapper.map(body, "cluster.local/ns/default/sa/unknown");
        if (signal == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "could not map Tetragon event")).build();
        }
        var assessment = engine.addSignal(signal);
        audit.record("tetragon", signal.getSpiffeId(), signal.getType());
        return Response.ok(assessment).build();
    }

    @POST
    @Path("/findings")
    public Response addFinding(@Valid VulnerabilityFinding finding) {
        var assessment = engine.upsertFinding(finding);
        audit.record("finding", finding.getSpiffeId(), finding.getId());
        return Response.ok(assessment).build();
    }
}
