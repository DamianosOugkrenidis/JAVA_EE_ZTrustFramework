import java.time.Instant;

import org.ztrust.risk.engine.RiskEngine;
import org.ztrust.risk.eval.EvalParams;
import org.ztrust.risk.eval.EvalService;
import org.ztrust.risk.eval.MutableClock;
import org.ztrust.risk.model.RiskOptions;
import org.ztrust.risk.model.RiskSignal;

/** Indicative terminal execution of the Java EE risk engine + evaluation. */
public final class Demo {

    public static void main(String[] args) {
        String id = "cluster.local/ns/default/sa/telecom-sa";
        var clock = new MutableClock(Instant.EPOCH);
        var engine = new RiskEngine(new RiskOptions(), clock);

        engine.addSignal(new RiskSignal(id, "privilege_escalation", 8, 10, "falco", 0));
        var a = engine.assess(id);
        System.out.println("[risk] score=" + a.getScore() + " level=" + a.getLevel() + " quarantined=" + a.isQuarantined());

        clock.set(Instant.EPOCH.plusSeconds(120));
        var b = engine.assess(id);
        System.out.println("[risk] after 120s (half-life) score=" + b.getScore() + " level=" + b.getLevel());

        var eval = new EvalService().run(new EvalParams());
        System.out.println("[eval] containment=" + eval.getContainment()
                + " mttd=" + eval.getMttdMean()
                + " fpr=" + eval.getFpr()
                + " sweepPoints=" + eval.getSweep().size());
    }
}
