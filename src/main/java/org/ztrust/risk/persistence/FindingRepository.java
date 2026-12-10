package org.ztrust.risk.persistence;

import java.util.List;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.ztrust.risk.model.VulnerabilityFinding;

/** Persists vulnerability findings (best-effort). */
@Stateless
public class FindingRepository {

    @PersistenceContext(unitName = "ztrust")
    private EntityManager em;

    public void save(VulnerabilityFinding finding) {
        try {
            em.persist(new FindingEntity(finding.getSpiffeId(), finding.getId(),
                    finding.getSeverity(), finding.getBaseRisk()));
        } catch (Exception ignored) {
            // database optional
        }
    }

    public List<FindingEntity> all() {
        try {
            return em.createQuery("select f from FindingEntity f order by f.id desc", FindingEntity.class)
                    .getResultList();
        } catch (Exception e) {
            return List.of();
        }
    }

    public void delete(Long id) {
        try {
            FindingEntity entity = em.find(FindingEntity.class, id);
            if (entity != null) {
                em.remove(entity);
            }
        } catch (Exception ignored) {
            // database optional
        }
    }
}
