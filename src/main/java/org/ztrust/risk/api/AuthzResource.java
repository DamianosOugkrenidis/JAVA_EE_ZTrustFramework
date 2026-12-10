package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.authz.AuthzCore;
import org.ztrust.risk.authz.AuthzDecision;
import org.ztrust.risk.authz.AuthzOptions;
import org.ztrust.risk.authz.AuthzRequest;
import org.ztrust.risk.authz.RiskLookup;
import org.ztrust.risk.policy.PolicyService;

/** Policy Decision API (identity + allow-list + risk gate, with live lookup). */
@Path("/v1/authz")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthzResource {

    @Inject
    PolicyService policy;

    @Inject
    RiskLookup lookup;

    private final AuthzOptions options = new AuthzOptions();

    @POST
    @Path("/check")
    public Response check(AuthzRequest request) {
        String principal = request.getPrincipal();
        if ((principal == null || principal.isBlank()) && request.getXfcc() != null) {
            principal = AuthzCore.principalFromXfcc(request.getXfcc());
        }

        String sensitivity = AuthzCore.sensitivity(request.getMethod(), request.getPath(), options.sensitivity);

        String level = request.getLevel();
        double score = request.getScore();
        if ((level == null || level.isBlank()) && principal != null && !principal.isBlank()) {
            RiskLookup.Entry entry = lookup.get(principal, sensitivity);
            level = entry.getLevel();
            score = entry.getScore();
        }

        AuthzDecision decision = AuthzCore.decide(principal, request.getMethod(), request.getPath(),
                level, score, sensitivity, policy);
        return Response.status(decision.isAllowed() ? Response.Status.OK : Response.Status.FORBIDDEN)
                .entity(decision).build();
    }

    @GET
    @Path("/sensitivity")
    public Response sensitivity(@QueryParam("method") String method, @QueryParam("path") String path) {
        String value = AuthzCore.sensitivity(
                method == null ? "GET" : method,
                path == null ? "/" : path,
                options.sensitivity);
        return Response.ok(Map.of("sensitivity", value)).build();
    }
}
