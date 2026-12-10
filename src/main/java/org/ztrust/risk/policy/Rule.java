package org.ztrust.risk.policy;

import java.util.ArrayList;
import java.util.List;

/** A static identity allow-list entry (principal -> methods/prefixes). */
public class Rule {

    public List<String> methods = new ArrayList<>();
    public List<String> prefixes = new ArrayList<>();

    public Rule() {
    }

    public Rule(List<String> methods, List<String> prefixes) {
        this.methods = methods;
        this.prefixes = prefixes;
    }

    public List<String> getMethods() { return methods; }
    public List<String> getPrefixes() { return prefixes; }
    public void setMethods(List<String> methods) { this.methods = methods; }
    public void setPrefixes(List<String> prefixes) { this.prefixes = prefixes; }
}
