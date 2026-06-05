package com.yash.ai.role_based_llm_platform.repo;

import com.yash.ai.role_based_llm_platform.entity.ApiErrorLog;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ApiErrorLogRepository {

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ //
    //  WRITE
    // ------------------------------------------------------------------ //

    public ApiErrorLog save(ApiErrorLog log) {
        em.persist(log);
        return log;
    }

    // ------------------------------------------------------------------ //
    //  READ — all built with CriteriaBuilder
    // ------------------------------------------------------------------ //

    /** All errors for a specific user, newest first */
    public List<ApiErrorLog> findByUsername(String username) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ApiErrorLog> cq = cb.createQuery(ApiErrorLog.class);
        Root<ApiErrorLog> root = cq.from(ApiErrorLog.class);

        cq.where(cb.equal(root.get("username"), username))
          .orderBy(cb.desc(root.get("occurredAt")));

        return em.createQuery(cq).getResultList();
    }

    /** All errors on a specific endpoint, newest first */
    public List<ApiErrorLog> findByEndpoint(String endpoint) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ApiErrorLog> cq = cb.createQuery(ApiErrorLog.class);
        Root<ApiErrorLog> root = cq.from(ApiErrorLog.class);

        cq.where(cb.equal(root.get("endpoint"), endpoint))
          .orderBy(cb.desc(root.get("occurredAt")));

        return em.createQuery(cq).getResultList();
    }

    /** All errors of a specific exception type */
    public List<ApiErrorLog> findByErrorType(String errorType) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ApiErrorLog> cq = cb.createQuery(ApiErrorLog.class);
        Root<ApiErrorLog> root = cq.from(ApiErrorLog.class);

        cq.where(cb.equal(root.get("errorType"), errorType))
          .orderBy(cb.desc(root.get("occurredAt")));

        return em.createQuery(cq).getResultList();
    }

    /** Errors that occurred after a given timestamp */
    public List<ApiErrorLog> findAfter(LocalDateTime since) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ApiErrorLog> cq = cb.createQuery(ApiErrorLog.class);
        Root<ApiErrorLog> root = cq.from(ApiErrorLog.class);

        cq.where(cb.greaterThanOrEqualTo(root.get("occurredAt"), since))
          .orderBy(cb.desc(root.get("occurredAt")));

        return em.createQuery(cq).getResultList();
    }

    /**
     * Flexible search — all params optional.
     * Filter by username, endpoint, errorType in any combination.
     */
    public List<ApiErrorLog> search(String username, String endpoint, String errorType) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ApiErrorLog> cq = cb.createQuery(ApiErrorLog.class);
        Root<ApiErrorLog> root = cq.from(ApiErrorLog.class);

        List<Predicate> predicates = new ArrayList<>();

        if (username != null && !username.isBlank()) {
            predicates.add(cb.equal(root.get("username"), username));
        }
        if (endpoint != null && !endpoint.isBlank()) {
            predicates.add(cb.like(root.get("endpoint"), "%" + endpoint + "%"));
        }
        if (errorType != null && !errorType.isBlank()) {
            predicates.add(cb.equal(root.get("errorType"), errorType));
        }

        cq.where(predicates.toArray(new Predicate[0]))
          .orderBy(cb.desc(root.get("occurredAt")));

        return em.createQuery(cq).getResultList();
    }

    /** All errors, newest first — for admin view */
    public List<ApiErrorLog> findAll(int limit) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ApiErrorLog> cq = cb.createQuery(ApiErrorLog.class);
        Root<ApiErrorLog> root = cq.from(ApiErrorLog.class);
        cq.orderBy(cb.desc(root.get("occurredAt")));

        return em.createQuery(cq)
                .setMaxResults(limit)
                .getResultList();
    }
}
