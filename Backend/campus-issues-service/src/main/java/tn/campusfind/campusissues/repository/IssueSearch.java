package tn.campusfind.campusissues.repository;

import tn.campusfind.campusissues.domain.Issue;
import tn.campusfind.campusissues.domain.IssueStatus;
import tn.campusfind.campusissues.domain.IssueType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class IssueSearch {

	private IssueSearch() {
	}

	public static Specification<Issue> of(Long userId, IssueStatus status, IssueType type, Long spaceId) {
		return of(userId, status, type, spaceId, null);
	}

	public static Specification<Issue> of(Long userId, IssueStatus status, IssueType type, Long spaceId, String q) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (userId != null) {
				predicates.add(cb.equal(root.get("userId"), userId));
			}
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (type != null) {
				predicates.add(cb.equal(root.get("type"), type));
			}
			if (spaceId != null) {
				predicates.add(cb.equal(root.get("spaceId"), spaceId));
			}
			if (q != null && !q.isBlank()) {
				String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.or(
						cb.like(cb.lower(root.get("title")), pattern),
						cb.like(cb.lower(root.get("description")), pattern)
				));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}
