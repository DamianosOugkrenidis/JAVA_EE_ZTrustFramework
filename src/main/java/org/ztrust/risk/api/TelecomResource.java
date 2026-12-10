package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Telecom REST surface (parity with ZTrustTelecom REST endpoints). */
@Path("/api/telecom")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TelecomResource {

    @Inject
    TelecomStore store;

    @GET
    @Path("/nodes")
    public Response nodes() {
        return Response.ok(Map.of("count", store.nodesCount(), "nodes", store.nodes())).build();
    }

    @POST
    @Path("/nodes")
    public Response addNode(Map<String, String> body) {
        String id = body.getOrDefault("id", "node-" + store.nodesCount());
        String type = body.getOrDefault("type", "UPF");
        return Response.ok(store.addNode(id, type)).build();
    }

    @GET
    @Path("/slices")
    public Response slices() {
        return Response.ok(store.slices()).build();
    }

    @GET
    @Path("/calls")
    public Response calls() {
        return Response.ok(Map.of("active", store.activeCalls(), "calls", store.calls())).build();
    }

    @POST
    @Path("/calls")
    public Response startCall(Map<String, String> body) {
        return Response.ok(store.startCall(body.getOrDefault("from", "ue-1"), body.getOrDefault("to", "ue-2"))).build();
    }

    @GET
    @Path("/messages")
    public Response messages() {
        return Response.ok(Map.of("count", store.messagesCount(), "messages", store.messages())).build();
    }

    @POST
    @Path("/messages")
    public Response sendMessage(Map<String, String> body) {
        return Response.ok(store.sendMessage(body.getOrDefault("topic", "telemetry"),
                body.getOrDefault("payload", "{}"))).build();
    }

    @GET
    @Path("/diameter")
    public Response diameter() {
        return Response.ok(store.diameterPeers()).build();
    }

    @GET
    @Path("/media")
    public Response media() {
        return Response.ok(Map.of(
                "srtp", "AES_CM_128_HMAC_SHA1_80",
                "rtcp", "enabled",
                "codecs", new String[] { "AMR-WB", "OPUS", "G.711" })).build();
    }
}
