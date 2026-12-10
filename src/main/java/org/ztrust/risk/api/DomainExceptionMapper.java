package org.ztrust.risk.api;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Maps IllegalArgumentException (domain validation) to a 400 ProblemDetail. */
@Provider
public class DomainExceptionMapper implements ExceptionMapper<IllegalArgumentException> {

    @Override
    public Response toResponse(IllegalArgumentException ex) {
        return Response.status(Response.Status.BAD_REQUEST)
                .entity(ProblemDetail.of(400, "Bad Request", ex.getMessage()))
                .build();
    }
}
