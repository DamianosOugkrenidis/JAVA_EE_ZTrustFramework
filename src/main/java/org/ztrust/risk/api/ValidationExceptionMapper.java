package org.ztrust.risk.api;

import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Maps Bean Validation failures to a 400 ProblemDetail. */
@Provider
public class ValidationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Override
    public Response toResponse(ConstraintViolationException ex) {
        ProblemDetail detail = ProblemDetail.of(400, "Bad Request", "validation failed");
        for (var v : ex.getConstraintViolations()) {
            detail.with(v.getPropertyPath().toString(), v.getMessage());
        }
        return Response.status(Response.Status.BAD_REQUEST).entity(detail).build();
    }
}
