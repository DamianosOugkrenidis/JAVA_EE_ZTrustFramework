package org.ztrust.risk.persistence;

import java.util.List;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Persists audit events (best-effort: never breaks the PDP hot path). */
@Stateless
public class AuditRepository {

    @PersistenceContext(unitName = "ztrust")
    private EntityManager em;

    public void record(AuditEvent event) {
        try {
            em.persist(event);
        } catch (Exception ignored) {
            // persistence is optional; the engine keeps an in-memory audit trail
        }
    }

    public List<AuditEvent> recent(int limit) {
        try {
            return em.createQuery("select a from AuditEvent a order by a.id desc", AuditEvent.class)
                    .setMaxResults(Math.max(1, limit))
                    .getResultList();
        } catch (Exception e) {
            return List.of();
        }
    }
}
