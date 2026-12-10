package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.telemetry.TelemetryGrpcServer;

/** Reports the gRPC telemetry server status. */
@Path("/api/telecom/grpc")
@Produces(MediaType.APPLICATION_JSON)
public class GrpcStatusResource {

    @Inject
    TelemetryGrpcServer server;

    @GET
    public Response status() {
        return Response.ok(Map.of(
                "service", "Telemetry",
                "running", server.isRunning(),
                "port", server.port())).build();
    }
}
