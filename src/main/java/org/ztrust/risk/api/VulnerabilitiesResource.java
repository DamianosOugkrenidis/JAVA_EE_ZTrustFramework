package org.ztrust.risk.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.VulnerabilityFinding;
import org.ztrust.risk.persistence.FindingRepository;

/** Vulnerability findings: apply to base risk + persist (JPA). */
@Path("/v1/vulnerabilities")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VulnerabilitiesResource {

    @Inject
    RiskEngine engine;

    @Inject
    FindingRepository repository;

    @POST
    public Response create(VulnerabilityFinding finding) {
        var assessment = engine.upsertFinding(finding);
        repository.save(finding);
        return Response.ok(assessment).build();
    }

    @GET
    public Response list() {
        return Response.ok(repository.all()).build();
    }

    @DELETE
    public Response delete(@QueryParam("id") Long id) {
        repository.delete(id);
        return Response.noContent().build();
    }
}
