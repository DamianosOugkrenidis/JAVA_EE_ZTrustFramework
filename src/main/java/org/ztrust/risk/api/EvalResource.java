package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.eval.EvalParams;
import org.ztrust.risk.eval.EvalService;

/** Offline Monte-Carlo evaluation endpoint. */
@Path("/v1/eval")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EvalResource {

    @Inject
    EvalService eval;

    @POST
    @Path("/run")
    public Response run(EvalParams params) {
        return Response.ok(eval.run(params)).build();
    }
}
