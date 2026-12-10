package org.ztrust.risk.schedule;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskSnapshot;

/** Restores the persisted risk snapshot on startup (parity with graceful persistence). */
@Singleton
@Startup
public class StateBootstrap {

    @Inject
    RiskEngine engine;

    private final java.nio.file.Path path =
            java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "ztrust-risk-java-snapshot.json");

    @PostConstruct
    void load() {
        if (!Files.exists(path)) {
            return;
        }
        try (JsonReader reader = Json.createReader(Files.newBufferedReader(path))) {
            JsonObject root = reader.readObject();
            String at = root.getString("at", "");
            List<RiskSnapshot.WorkloadSnapshot> workloads = new ArrayList<>();
            JsonArray arr = root.getJsonArray("workloads");
            if (arr != null) {
                for (var wv : arr) {
                    JsonObject wo = wv.asJsonObject();
                    List<RiskSnapshot.SignalSnapshot> signals = new ArrayList<>();
                    JsonArray sa = wo.getJsonArray("signals");
                    if (sa != null) {
                        for (var sv : sa) {
                            JsonObject so = sv.asJsonObject();
                            signals.add(new RiskSnapshot.SignalSnapshot(
                                    so.getJsonNumber("value").doubleValue(),
                                    so.getString("at", ""),
                                    so.getString("type", ""),
                                    so.getString("source", ""),
                                    so.getJsonNumber("halfLife").doubleValue()));
                        }
                    }
                    workloads.add(new RiskSnapshot.WorkloadSnapshot(
                            wo.getString("spiffeId", ""),
                            wo.getJsonNumber("baseRisk").doubleValue(),
                            null,
                            signals));
                }
            }
            engine.restore(new RiskSnapshot(at, workloads));
        } catch (Exception ignored) {
            // corrupt/absent snapshot: start fresh
        }
    }
}
