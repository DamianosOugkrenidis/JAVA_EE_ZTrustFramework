package org.ztrust.risk.telemetry;

import io.grpc.stub.StreamObserver;

import org.ztrust.risk.engine.RiskEngine;

/** gRPC implementation of the telemetry service (risk lookup over HTTP/2). */
public final class TelemetryServiceImpl extends TelemetryGrpc.TelemetryImplBase {

    private final RiskEngine engine;

    public TelemetryServiceImpl(RiskEngine engine) {
        this.engine = engine;
    }

    @Override
    public void getRisk(TelemetryRequest request, StreamObserver<TelemetryReply> observer) {
        var assessment = engine.assess(request.getSpiffeId());
        observer.onNext(TelemetryReply.newBuilder()
                .setSpiffeId(request.getSpiffeId())
                .setScore(assessment.getScore())
                .setLevel(assessment.getLevel().name())
                .setWorkloads(engine.workloadCount())
                .build());
        observer.onCompleted();
    }
}
