package org.ztrust.risk.api;

import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.ztrust.risk.model.RiskLevel;
import org.ztrust.risk.model.RiskProfile;

/** Sensitivity profile management + classification helper. */
@Path("/v1/profiles")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProfilesResource {

    @Inject
    ProfileRegistry registry;

    @GET
    public Response all() {
        return Response.ok(registry.all()).build();
    }

    @GET
    @Path("/{name}")
    public Response get(@PathParam("name") String name) {
        RiskProfile p = registry.get(name);
        return p == null ? Response.status(Response.Status.NOT_FOUND).build() : Response.ok(p).build();
    }

    @PUT
    @Path("/{name}")
    public Response put(@PathParam("name") String name, RiskProfile profile) {
        registry.put(name, profile);
        return Response.ok(registry.get(name)).build();
    }

    @GET
    @Path("/{name}/classify")
    public Response classify(@PathParam("name") String name, @QueryParam("score") double score) {
        RiskLevel level = registry.classify(name, score);
        if (level == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(Map.of("profile", name, "score", score, "level", level.name())).build();
    }
}
