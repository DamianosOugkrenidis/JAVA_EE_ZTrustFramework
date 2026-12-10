package org.ztrust.risk.api;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/** JAX-RS application (Jakarta EE). Deploys as a WAR on WildFly/Payara. */
@ApplicationPath("/")
@OpenAPIDefinition(info = @Info(
        title = "ZTrust Risk-Adaptive API (Java EE)",
        version = "1.0.0",
        description = "Dynamic risk-adaptive authorization engine: SPIFFE/principal risk scoring for OPA/Envoy."))
public class ZTrustApplication extends Application {
}
