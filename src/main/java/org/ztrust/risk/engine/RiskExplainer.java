package org.ztrust.risk.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.ztrust.risk.model.RiskAssessment;
import org.ztrust.risk.model.RiskExplanation;
import org.ztrust.risk.model.SignalContribution;

/** Turns an assessment into an explanation (base vs dynamic risk + dominant signals). */
public final class RiskExplainer {

    private RiskExplainer() {
    }

    public static RiskExplanation explain(RiskAssessment assessment, int top) {
        List<SignalContribution> ordered = new ArrayList<>(assessment.getActiveSignals());
        ordered.sort(Comparator.comparingDouble(SignalContribution::getValue).reversed());

        double dynamic = 0;
        for (SignalContribution c : ordered) {
            dynamic += c.getValue();
        }
        String dominant = ordered.isEmpty() ? "none" : ordered.get(0).getType();
        int n = Math.min(Math.max(0, top), ordered.size());
        return new RiskExplanation(
                assessment.getSpiffeId(),
                assessment.getScore(),
                assessment.getLevel(),
                assessment.getBaseRisk(),
                Math.round(dynamic * 1000.0) / 1000.0,
                dominant,
                new ArrayList<>(ordered.subList(0, n)));
    }
}
