package org.ztrust.risk.telecom;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.enterprise.context.ApplicationScoped;

/** 5G network-slice manager (create/list). */
@ApplicationScoped
public class SliceManager {

    private final Map<String, Map<String, Object>> slices = new ConcurrentHashMap<>();
    private final AtomicInteger counter = new AtomicInteger();

    public SliceManager() {
        create(1, "000001");
        create(2, "000002");
    }

    public Map<String, Object> create(int sst, String sd) {
        String id = "slice-" + counter.incrementAndGet();
        Map<String, Object> slice = new LinkedHashMap<>();
        slice.put("id", id);
        slice.put("sst", sst);
        slice.put("sd", sd);
        slice.put("status", "ACTIVE");
        slices.put(id, slice);
        return slice;
    }

    public List<Map<String, Object>> list() {
        return List.copyOf(slices.values());
    }

    public boolean delete(String id) {
        return slices.remove(id) != null;
    }

    public int count() {
        return slices.size();
    }
}
