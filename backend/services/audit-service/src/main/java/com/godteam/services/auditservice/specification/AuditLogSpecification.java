package com.godteam.services.auditservice.specification;

import com.godteam.services.auditservice.entity.AuditLog;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuditLogSpecification {

    public static Specification<AuditLog> search(String action, Long userId, String entity, 
                                                   Long entityId, LocalDateTime from, LocalDateTime to) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always filter out deleted records
            Predicate notDeleted = criteriaBuilder.or(
                    criteriaBuilder.isFalse(root.get("deleted")),
                    criteriaBuilder.isNull(root.get("deleted"))
            );
            predicates.add(notDeleted);

            // Action filter
            if (action != null && !action.trim().isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("action"), action));
            }

            // User ID filter
            if (userId != null) {
                predicates.add(criteriaBuilder.equal(root.get("userId"), userId));
            }

            // Entity filter
            if (entity != null && !entity.trim().isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("entity"), entity));
            }

            // Entity ID filter
            if (entityId != null) {
                predicates.add(criteriaBuilder.equal(root.get("entityId"), entityId));
            }

            // Date range filters - only add if not null
            if (from != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }

            if (to != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("occurredAt"), to));
            }

            // Order by occurredAt descending
            query.orderBy(criteriaBuilder.desc(root.get("occurredAt")));

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}

