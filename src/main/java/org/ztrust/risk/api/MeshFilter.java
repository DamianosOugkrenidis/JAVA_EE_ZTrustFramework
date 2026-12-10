package org.ztrust.risk.api;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

/** Optional defense-in-depth: require mesh-originated traffic (env ZTRUST_REQUIRE_MESH=true). */
@Provider
@Priority(Priorities.AUTHENTICATION - 10)
public class MeshFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext ctx) {
        String require = System.getenv().getOrDefault("ZTRUST_REQUIRE_MESH", "false");
        if (!"true".equalsIgnoreCase(require)) {
            return;
        }

        String path = RateLimitFilter.strip(ctx.getUriInfo().getPath());
        if (path.startsWith("healthz") || path.startsWith("ready") || path.startsWith("metrics")) {
            return;
        }

        boolean fromMesh = ctx.getHeaderString("x-envoy-internal") != null
                || ctx.getHeaderString("x-request-id") != null
                || ctx.getHeaderString("x-forwarded-client-cert") != null;

        if (!fromMesh) {
            ctx.abortWith(Response.status(Response.Status.FORBIDDEN)
                    .entity(ProblemDetail.of(403, "Forbidden", "service mesh required"))
                    .build());
        }
    }
}
