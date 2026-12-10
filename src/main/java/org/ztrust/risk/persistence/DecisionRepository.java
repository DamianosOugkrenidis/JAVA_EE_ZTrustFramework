package org.ztrust.risk.persistence;

import java.util.List;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Persists authorization decisions (best-effort). */
@Stateless
public class DecisionRepository {

    @PersistenceContext(unitName = "ztrust")
    private EntityManager em;

    public void record(String principal, boolean allowed, String level, String reason, String at) {
        try {
            em.persist(new DecisionEntity(principal, allowed, level, reason, at));
        } catch (Exception ignored) {
            // database optional
        }
    }

    public List<DecisionEntity> recent(int limit) {
        try {
            return em.createQuery("select d from DecisionEntity d order by d.id desc", DecisionEntity.class)
                    .setMaxResults(Math.max(1, limit))
                    .getResultList();
        } catch (Exception e) {
            return List.of();
        }
    }
}
