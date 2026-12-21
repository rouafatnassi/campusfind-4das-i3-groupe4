package tn.campusfind.campusissues.repository;

import tn.campusfind.campusissues.domain.IssueHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueHistoryRepository extends JpaRepository<IssueHistory, Long> {

	List<IssueHistory> findByIssue_IdOrderByChangedAtAsc(Long issueId);
}
