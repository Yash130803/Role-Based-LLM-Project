package com.yash.ai.role_based_llm_platform.repo;

import com.yash.ai.role_based_llm_platform.entity.UserChatSession;
import com.yash.ai.role_based_llm_platform.entity.Users;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserChatSessionRepository {

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ //
    //  WRITE
    // ------------------------------------------------------------------ //

    public UserChatSession save(UserChatSession session) {
        if (session.getId() == null) {
            em.persist(session);
            return session;
        }
        return em.merge(session);
    }

    // ------------------------------------------------------------------ //
    //  READ — all built with CriteriaBuilder
    // ------------------------------------------------------------------ //

    /**
     * Find the single active session for a user (1 row per user).
     */
    public Optional<UserChatSession> findByUser(Users user) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<UserChatSession> cq = cb.createQuery(UserChatSession.class);
        Root<UserChatSession> root = cq.from(UserChatSession.class);

        Predicate byUser = cb.equal(root.get("user"), user);
        cq.where(byUser);

        try {
            return Optional.of(em.createQuery(cq).getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /**
     * Find session by username string.
     */
    public Optional<UserChatSession> findByUsername(String username) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<UserChatSession> cq = cb.createQuery(UserChatSession.class);
        Root<UserChatSession> root = cq.from(UserChatSession.class);

        cq.where(cb.equal(root.get("username"), username));

        try {
            return Optional.of(em.createQuery(cq).getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /**
     * Find session by UUID.
     */
    public Optional<UserChatSession> findByUuid(UUID uuid) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<UserChatSession> cq = cb.createQuery(UserChatSession.class);
        Root<UserChatSession> root = cq.from(UserChatSession.class);

        cq.where(cb.equal(root.get("uuid"), uuid));

        try {
            return Optional.of(em.createQuery(cq).getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /**
     * Find all sessions updated after a given date — useful for admin/audit queries.
     */
    public List<UserChatSession> findSessionsUpdatedAfter(LocalDateTime since) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<UserChatSession> cq = cb.createQuery(UserChatSession.class);
        Root<UserChatSession> root = cq.from(UserChatSession.class);

        Predicate afterDate = cb.greaterThanOrEqualTo(root.get("updatedAt"), since);
        cq.where(afterDate).orderBy(cb.desc(root.get("updatedAt")));

        return em.createQuery(cq).getResultList();
    }

    /**
     * Find all sessions (e.g., for admin listing).
     */
    public List<UserChatSession> findAll() {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<UserChatSession> cq = cb.createQuery(UserChatSession.class);
        Root<UserChatSession> root = cq.from(UserChatSession.class);
        cq.orderBy(cb.desc(root.get("updatedAt")));
        return em.createQuery(cq).getResultList();
    }
}
