package org.ztrust.risk.api;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Catch-all mapper so unhandled errors never leak a stack trace to clients. */
@Provider
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {

    @Override
    public Response toResponse(Throwable ex) {
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(ProblemDetail.of(500, "Internal Server Error", "unexpected error"))
                .build();
    }
}
