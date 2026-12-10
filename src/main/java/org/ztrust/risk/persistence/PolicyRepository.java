package org.ztrust.risk.persistence;

import java.util.List;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Persists the allow-list (best-effort; in-memory store remains authoritative). */
@Stateless
public class PolicyRepository {

    @PersistenceContext(unitName = "ztrust")
    private EntityManager em;

    public List<PolicyRuleEntity> all() {
        try {
            return em.createQuery("select p from PolicyRuleEntity p", PolicyRuleEntity.class).getResultList();
        } catch (Exception e) {
            return List.of();
        }
    }

    public void upsert(String principal, String methodsCsv, String prefixesCsv) {
        try {
            List<PolicyRuleEntity> existing = em
                    .createQuery("select p from PolicyRuleEntity p where p.principal = :p", PolicyRuleEntity.class)
                    .setParameter("p", principal)
                    .getResultList();
            PolicyRuleEntity entity = existing.isEmpty() ? new PolicyRuleEntity() : existing.get(0);
            entity.setPrincipal(principal);
            entity.setMethodsCsv(methodsCsv);
            entity.setPrefixesCsv(prefixesCsv);
            if (entity.getId() == null) {
                em.persist(entity);
            } else {
                em.merge(entity);
            }
        } catch (Exception ignored) {
            // database optional
        }
    }

    public void delete(String principal) {
        try {
            em.createQuery("delete from PolicyRuleEntity p where p.principal = :p")
              .setParameter("p", principal)
              .executeUpdate();
        } catch (Exception ignored) {
            // database optional
        }
    }
}
