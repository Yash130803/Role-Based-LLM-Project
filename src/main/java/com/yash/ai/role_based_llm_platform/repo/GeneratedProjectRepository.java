package com.yash.ai.role_based_llm_platform.repo;

import com.yash.ai.role_based_llm_platform.entity.GeneratedProject;
import com.yash.ai.role_based_llm_platform.entity.Users;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class GeneratedProjectRepository {

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ //
    //  WRITE
    // ------------------------------------------------------------------ //

    public GeneratedProject save(GeneratedProject project) {
        if (project.getId() == null) {
            em.persist(project);
            return project;
        }
        return em.merge(project);
    }

    // ------------------------------------------------------------------ //
    //  READ — all built with CriteriaBuilder
    // ------------------------------------------------------------------ //

    /** Find by internal UUID */
    public Optional<GeneratedProject> findByUuid(UUID uuid) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<GeneratedProject> cq = cb.createQuery(GeneratedProject.class);
        Root<GeneratedProject> root = cq.from(GeneratedProject.class);

        cq.where(cb.equal(root.get("uuid"), uuid));

        try {
            return Optional.of(em.createQuery(cq).getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /** All projects created by a specific user, newest first */
    public List<GeneratedProject> findByUser(Users user) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<GeneratedProject> cq = cb.createQuery(GeneratedProject.class);
        Root<GeneratedProject> root = cq.from(GeneratedProject.class);

        cq.where(cb.equal(root.get("user"), user))
          .orderBy(cb.desc(root.get("createdAt")));

        return em.createQuery(cq).getResultList();
    }

    /** All projects for a given backend service name (case-insensitive) */
    public List<GeneratedProject> findByBackendServiceName(String backendServiceName) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<GeneratedProject> cq = cb.createQuery(GeneratedProject.class);
        Root<GeneratedProject> root = cq.from(GeneratedProject.class);

        cq.where(cb.equal(
                cb.lower(root.get("backendServiceName")),
                backendServiceName.toLowerCase()
        )).orderBy(cb.desc(root.get("createdAt")));

        return em.createQuery(cq).getResultList();
    }

    /** All projects for a given backend service path on disk */
    public List<GeneratedProject> findByBackendServicePath(String backendServicePath) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<GeneratedProject> cq = cb.createQuery(GeneratedProject.class);
        Root<GeneratedProject> root = cq.from(GeneratedProject.class);

        cq.where(cb.equal(root.get("backendServicePath"), backendServicePath))
          .orderBy(cb.desc(root.get("createdAt")));

        return em.createQuery(cq).getResultList();
    }

    /**
     * Flexible search — filter by any combination of user, framework, backendServiceName.
     * All filters are optional (pass null to skip).
     */
    public List<GeneratedProject> search(Users user, String framework, String backendServiceName) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<GeneratedProject> cq = cb.createQuery(GeneratedProject.class);
        Root<GeneratedProject> root = cq.from(GeneratedProject.class);

        List<Predicate> predicates = new ArrayList<>();

        if (user != null) {
            predicates.add(cb.equal(root.get("user"), user));
        }
        if (framework != null && !framework.isBlank()) {
            predicates.add(cb.equal(cb.upper(root.get("framework")), framework.toUpperCase()));
        }
        if (backendServiceName != null && !backendServiceName.isBlank()) {
            predicates.add(cb.equal(
                    cb.lower(root.get("backendServiceName")),
                    backendServiceName.toLowerCase()
            ));
        }

        cq.where(predicates.toArray(new Predicate[0]))
          .orderBy(cb.desc(root.get("createdAt")));

        return em.createQuery(cq).getResultList();
    }

    /** All projects, newest first */
    public List<GeneratedProject> findAll() {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<GeneratedProject> cq = cb.createQuery(GeneratedProject.class);
        Root<GeneratedProject> root = cq.from(GeneratedProject.class);
        cq.orderBy(cb.desc(root.get("createdAt")));
        return em.createQuery(cq).getResultList();
    }
}
