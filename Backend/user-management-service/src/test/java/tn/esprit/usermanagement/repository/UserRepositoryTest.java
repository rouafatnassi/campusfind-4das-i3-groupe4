package tn.esprit.usermanagement.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.domain.UserStatus;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findsTheIdWithoutLoadingTheUserEntity() {
        User user = userRepository.saveAndFlush(new User(
                "Amira", "Ben Ali", "amira", "amira@example.com",
                "encoded-password", null, null, Role.STUDENT, UserStatus.ACTIVE
        ));

        assertThat(userRepository.findUserId(user.getId())).contains(user.getId());
    }
}
