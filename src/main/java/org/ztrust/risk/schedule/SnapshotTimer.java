package org.ztrust.risk.schedule;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.model.RiskSnapshot;

/**
 * EJB timer that periodically snapshots the risk state to disk (graceful
 * durability) — demonstrates Jakarta EJB scheduling in the risk plane.
 */
@Singleton
@Startup
public class SnapshotTimer {

    private static final Logger LOG = Logger.getLogger(SnapshotTimer.class.getName());

    @Inject
    RiskEngine engine;

    private final Path path = Path.of(System.getProperty("java.io.tmpdir"), "ztrust-risk-java-snapshot.json");

    @Schedule(hour = "*", minute = "*", second = "*/30", persistent = false)
    public void tick() {
        try {
            RiskSnapshot snapshot = engine.snapshot();
            String json = "{\"at\":\"" + snapshot.getAt() + "\",\"workloads\":" + snapshot.getWorkloads().size() + "}";
            Files.writeString(path, json);
        } catch (Exception e) {
            LOG.fine(() -> "snapshot skipped: " + e.getMessage());
        }
    }

    public Path path() {
        return path;
    }
}
