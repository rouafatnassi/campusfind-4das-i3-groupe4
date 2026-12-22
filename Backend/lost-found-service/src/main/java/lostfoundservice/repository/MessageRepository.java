
package lostfoundservice.repository;

import lostfoundservice.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Integer> {
    List<Message> findByAnnonce_IdAnnonce(Integer idAnnonce);

}
