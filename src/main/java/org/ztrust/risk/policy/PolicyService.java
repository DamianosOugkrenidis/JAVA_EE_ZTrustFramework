package org.ztrust.risk.policy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.ztrust.risk.persistence.PolicyRepository;

/** Data-driven allow-list (principal -> reachable surface), JPA-persisted best-effort. */
@ApplicationScoped
public class PolicyService {

    @Inject
    PolicyRepository repository;

    private final Map<String, Rule> rules = new ConcurrentHashMap<>();

    public PolicyService() {
        seed();
    }

    private void seed() {
        rules.put("cluster.local/ns/default/sa/ztrust-api-sa", new Rule(List.of("GET", "POST"), List.of("/api/")));
        rules.put("cluster.local/ns/default/sa/telecom-client", new Rule(List.of("GET", "POST"), List.of("/api/")));
        rules.put("cluster.local/ns/default/sa/frontend-sa", new Rule(List.of("GET", "POST"), List.of("/api/")));
    }

    @PostConstruct
    void loadFromDatabase() {
        if (repository == null) {
            return;
        }
        var rows = repository.all();
        if (rows != null && !rows.isEmpty()) {
            rules.clear();
            for (var r : rows) {
                rules.put(r.getPrincipal(),
                        new Rule(split(r.getMethodsCsv()), split(r.getPrefixesCsv())));
            }
        }
    }

    public Map<String, Rule> all() {
        return new TreeMap<>(rules);
    }

    public Rule get(String principal) {
        return rules.get(principal);
    }

    public void upsert(String principal, Rule rule) {
        if (principal == null || principal.isBlank() || rule == null) {
            return;
        }
        rules.put(principal, rule);
        if (repository != null) {
            repository.upsert(principal, String.join(",", rule.getMethods()), String.join(",", rule.getPrefixes()));
        }
    }

    public boolean delete(String principal) {
        boolean removed = rules.remove(principal) != null;
        if (removed && repository != null) {
            repository.delete(principal);
        }
        return removed;
    }

    public boolean allows(String principal, String method, String path) {
        Rule r = rules.get(principal);
        if (r == null) {
            return false;
        }
        boolean methodOk = r.getMethods().stream().anyMatch(m -> m.equalsIgnoreCase(method));
        boolean pathOk = r.getPrefixes().stream().anyMatch(path::startsWith);
        return methodOk && pathOk;
    }

    private static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(csv.split(",")));
    }
}
