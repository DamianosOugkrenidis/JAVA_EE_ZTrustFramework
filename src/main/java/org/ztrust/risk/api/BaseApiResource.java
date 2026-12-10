package org.ztrust.risk.api;

import java.time.Instant;
import java.util.Map;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.authz.AuthzCore;

/** Base ZTrust API (parity with the .NET ZTrustApi). */
@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public class BaseApiResource {

    @GET
    @Path("/info")
    public Response info() {
        return Response.ok(Map.of(
                "service", "ZTrustApi (Java EE)",
                "version", "1.0.0",
                "framework", "Jakarta EE 10",
                "runtime", System.getProperty("java.vm.name", "JVM"),
                "timestamp", Instant.now().toString())).build();
    }

    @GET
    @Path("/public")
    public Response publicEndpoint() {
        return Response.ok(Map.of(
                "message", "Public endpoint - no authentication required",
                "timestamp", Instant.now().toString())).build();
    }

    @GET
    @Path("/secure")
    public Response secure(@HeaderParam("x-forwarded-client-cert") String xfcc,
                           @HeaderParam("x-spiffe-id") String spiffe) {
        String identity = (spiffe != null && !spiffe.isBlank()) ? spiffe : AuthzCore.principalFromXfcc(xfcc);
        if (identity == null || identity.isBlank()) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(Map.of("error", "Missing SPIFFE identity")).build();
        }
        return Response.ok(Map.of(
                "message", "Secure endpoint accessed successfully",
                "authorizedBy", identity,
                "timestamp", Instant.now().toString())).build();
    }
}
