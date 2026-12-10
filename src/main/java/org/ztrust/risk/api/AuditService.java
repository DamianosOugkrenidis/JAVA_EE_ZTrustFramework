package org.ztrust.risk.api;

import java.time.Instant;
import java.util.List;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;

import org.ztrust.risk.persistence.AuditEvent;
import org.ztrust.risk.persistence.AuditRepository;

/** EJB service facade for persisted audit events. */
@Stateless
public class AuditService {

    @EJB
    AuditRepository repository;

    public void record(String kind, String spiffeId, String detail) {
        repository.record(new AuditEvent(kind, spiffeId, detail, Instant.now().toString()));
    }

    public List<AuditEvent> recent(int limit) {
        return repository.recent(limit);
    }
}
