package org.ztrust.risk.api;

import java.nio.file.Files;

import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObjectBuilder;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskSnapshot;

/** Persist / restore the engine snapshot to a JSON file (JSON-P). */
@Path("/v1/admin/snapshot-file")
public class SnapshotResource {

    @Inject
    RiskEngine engine;

    private final java.nio.file.Path path =
            java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "ztrust-risk-java-snapshot.json");

    @POST
    @Produces(MediaType.APPLICATION_JSON)
    public Response save() {
        try {
            RiskSnapshot snapshot = engine.snapshot();
            Files.writeString(path, toJson(snapshot));
            return Response.ok(java.util.Map.of("saved", true, "path", path.toString(),
                    "workloads", snapshot.getWorkloads().size())).build();
        } catch (Exception e) {
            return Response.serverError().build();
        }
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response load() {
        try {
            if (!Files.exists(path)) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            return Response.ok(Files.readString(path)).build();
        } catch (Exception e) {
            return Response.serverError().build();
        }
    }

    @DELETE
    @Produces(MediaType.APPLICATION_JSON)
    public Response delete() {
        try {
            Files.deleteIfExists(path);
            return Response.ok(java.util.Map.of("deleted", true)).build();
        } catch (Exception e) {
            return Response.serverError().build();
        }
    }

    private static String toJson(RiskSnapshot snapshot) {
        JsonObjectBuilder root = Json.createObjectBuilder();
        root.add("at", snapshot.getAt() == null ? "" : snapshot.getAt());
        JsonArrayBuilder workloads = Json.createArrayBuilder();
        for (RiskSnapshot.WorkloadSnapshot w : snapshot.getWorkloads()) {
            JsonObjectBuilder wo = Json.createObjectBuilder();
            wo.add("spiffeId", w.getSpiffeId() == null ? "" : w.getSpiffeId());
            wo.add("baseRisk", w.getBaseRisk());
            JsonArrayBuilder signals = Json.createArrayBuilder();
            for (RiskSnapshot.SignalSnapshot s : w.getSignals()) {
                signals.add(Json.createObjectBuilder()
                        .add("value", s.getValue())
                        .add("at", s.getAt() == null ? "" : s.getAt())
                        .add("type", s.getType() == null ? "" : s.getType())
                        .add("source", s.getSource() == null ? "" : s.getSource())
                        .add("halfLife", s.getHalfLife()));
            }
            wo.add("signals", signals);
            workloads.add(wo);
        }
        root.add("workloads", workloads);
        return root.build().toString();
    }
}
