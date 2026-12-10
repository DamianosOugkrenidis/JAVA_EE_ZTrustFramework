package org.ztrust.risk.api;

import java.util.Map;

import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.jwt.JsonWebToken;

/** MicroProfile JWT demo endpoints: public identity + admin-only surface. */
@Path("/v1")
@Produces(MediaType.APPLICATION_JSON)
public class SecurityResource {

    @Inject
    Instance<JsonWebToken> jwtInstance;

    @GET
    @Path("/whoami")
    @PermitAll
    public Response whoami() {
        JsonWebToken jwt = jwtInstance.isResolvable() ? jwtInstance.get() : null;
        if (jwt == null) {
            return Response.ok(Map.of("subject", "anonymous")).build();
        }
        return Response.ok(Map.of(
                "subject", jwt.getSubject() == null ? "anonymous" : jwt.getSubject(),
                "groups", jwt.getGroups(),
                "issuer", jwt.getIssuer() == null ? "" : jwt.getIssuer())).build();
    }

    @GET
    @Path("/secure/admin")
    @RolesAllowed("admin")
    public Response adminOnly() {
        return Response.ok(Map.of("scope", "admin", "status", "authorized")).build();
    }
}
