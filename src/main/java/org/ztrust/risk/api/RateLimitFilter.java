package org.ztrust.risk.api;

import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

/** Fixed-window rate limiting on ingestion endpoints (429 on excess). */
@Provider
@Priority(Priorities.AUTHENTICATION + 10)
public class RateLimitFilter implements ContainerRequestFilter {

    private static final long WINDOW_MS = 10_000;
    private static final int LIMIT = 200;

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = strip(ctx.getUriInfo().getPath());
        if (!isIngest(ctx.getMethod(), path)) {
            return;
        }

        String client = ctx.getHeaderString("x-forwarded-for");
        if (client == null || client.isBlank()) {
            client = "local";
        }

        Window w = windows.computeIfAbsent(client, k -> new Window());
        boolean allowed;
        synchronized (w) {
            long now = System.currentTimeMillis();
            if (now - w.start > WINDOW_MS) {
                w.start = now;
                w.count = 0;
            }
            allowed = ++w.count <= LIMIT;
        }

        if (!allowed) {
            ctx.abortWith(Response.status(429)
                    .entity(ProblemDetail.of(429, "Too Many Requests", "ingestion rate limit exceeded"))
                    .build());
        }
    }

    static boolean isIngest(String method, String path) {
        return "POST".equalsIgnoreCase(method)
                && (path.startsWith("v1/signals") || path.startsWith("v1/findings"));
    }

    static String strip(String path) {
        return path != null && path.startsWith("/") ? path.substring(1) : path;
    }

    private static final class Window {
        long start = System.currentTimeMillis();
        int count;
    }
}
