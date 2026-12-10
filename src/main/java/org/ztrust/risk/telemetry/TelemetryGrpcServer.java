package org.ztrust.risk.telemetry;

import java.util.logging.Logger;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import org.ztrust.risk.engine.RiskEngine;

/** Starts the gRPC telemetry server on port 50051 alongside the WAR. */
@Singleton
@Startup
public class TelemetryGrpcServer {

    private static final Logger LOG = Logger.getLogger(TelemetryGrpcServer.class.getName());
    public static final int PORT = 50051;

    @Inject
    RiskEngine engine;

    private Server server;

    @PostConstruct
    void start() {
        try {
            server = NettyServerBuilder.forPort(PORT)
                    .addService(new TelemetryServiceImpl(engine))
                    .build()
                    .start();
            LOG.info("gRPC telemetry server started on :" + PORT);
        } catch (Exception e) {
            LOG.warning("gRPC telemetry server failed to start: " + e.getMessage());
        }
    }

    @PreDestroy
    void stop() {
        if (server != null) {
            server.shutdownNow();
        }
    }

    public boolean isRunning() {
        return server != null && !server.isShutdown();
    }

    public int port() {
        return PORT;
    }
}
