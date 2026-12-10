package org.ztrust.risk.eval;

/** Parameters of a Monte-Carlo evaluation run. */
public class EvalParams {

    private int benign = 200;
    private int attack = 100;
    private int duration = 90;
    private int step = 1;
    private long seed = 1234L;
    private String aggregation = "sum";
    private double halfLife = 120;
    private int quarantine = 0;

    public int getBenign() { return benign; }
    public void setBenign(int benign) { this.benign = benign; }

    public int getAttack() { return attack; }
    public void setAttack(int attack) { this.attack = attack; }

    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }

    public int getStep() { return step; }
    public void setStep(int step) { this.step = step; }

    public long getSeed() { return seed; }
    public void setSeed(long seed) { this.seed = seed; }

    public String getAggregation() { return aggregation; }
    public void setAggregation(String aggregation) { this.aggregation = aggregation; }

    public double getHalfLife() { return halfLife; }
    public void setHalfLife(double halfLife) { this.halfLife = halfLife; }

    public int getQuarantine() { return quarantine; }
    public void setQuarantine(int quarantine) { this.quarantine = quarantine; }
}
