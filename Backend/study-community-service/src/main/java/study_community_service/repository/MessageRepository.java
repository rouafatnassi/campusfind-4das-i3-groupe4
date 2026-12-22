package study_community_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study_community_service.domain.MessageGroupe;
import java.util.List;

public interface MessageRepository extends JpaRepository<MessageGroupe, Long> {
    List<MessageGroupe> findByGroupeIdAndSupprimeLeIsNullOrderByEnvoyeLeAsc(Long groupeId);
    void deleteByGroupeId(Long groupeId);
}
