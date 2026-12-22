package tn.campusfind.campusissues.repository;

import tn.campusfind.campusissues.domain.IssueComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IssueCommentRepository extends JpaRepository<IssueComment, Long> {

	Optional<IssueComment> findByIdAndIssue_Id(Long id, Long issueId);
}
