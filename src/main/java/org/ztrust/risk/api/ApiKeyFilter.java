package org.ztrust.risk.api;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

/**
 * Optional ingestion authentication. When the {@code ZTRUST_INGEST_KEY}
 * environment variable is set, POST /v1/signals* and /v1/findings require the
 * {@code x-zt-token} header (or {@code ?token=}) matching it.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class ApiKeyFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext ctx) {
        String key = System.getenv("ZTRUST_INGEST_KEY");
        if (key == null || key.isBlank()) {
            return;
        }

        String path = RateLimitFilter.strip(ctx.getUriInfo().getPath());
        if (!RateLimitFilter.isIngest(ctx.getMethod(), path)) {
            return;
        }

        String provided = ctx.getHeaderString("x-zt-token");
        if (provided == null || provided.isBlank()) {
            provided = ctx.getUriInfo().getQueryParameters().getFirst("token");
        }

        if (provided == null || !key.equals(provided)) {
            ctx.abortWith(Response.status(401)
                    .entity(ProblemDetail.of(401, "Unauthorized", "invalid ingestion token"))
                    .build());
        }
    }
}
