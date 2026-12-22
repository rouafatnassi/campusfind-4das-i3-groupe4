package tn.campusfind.campusissues.repository;

import tn.campusfind.campusissues.domain.IssuePhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IssuePhotoRepository extends JpaRepository<IssuePhoto, Long> {

	Optional<IssuePhoto> findByIdAndIssue_Id(Long id, Long issueId);
}
