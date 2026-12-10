package org.ztrust.risk.model;

/** How multiple active signals are combined into a score. */
public enum AggregationMode {
    SUM,
    SATURATING
}
