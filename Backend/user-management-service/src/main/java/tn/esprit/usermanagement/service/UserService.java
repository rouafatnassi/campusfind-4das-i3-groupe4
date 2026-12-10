package tn.esprit.usermanagement.service;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.domain.UserStatus;
import tn.esprit.usermanagement.repository.UserRepository;
import tn.esprit.usermanagement.web.CreateUserRequest;
import tn.esprit.usermanagement.web.UpdateUserRequest;
import tn.esprit.usermanagement.web.UserResponse;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse create(CreateUserRequest request) {
        ensureIdentifiersAvailable(request.email(), request.pseudo(), null);
        User user = new User(
                request.firstName().trim(), request.lastName().trim(), request.pseudo().trim(),
                request.email().trim(), passwordEncoder.encode(request.password()),
                request.profilePicture(), request.bio(), request.role(),
                request.status() == null ? UserStatus.ACTIVE : request.status()
        );
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getUser(id));
    }

    @Transactional(readOnly = true)
    public Long findExistingId(Long id) {
        return userRepository.findUserId(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public UserResponse findByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UserNotFoundException(email));
        return UserResponse.from(user);
    }

    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = getUser(id);
        ensureIdentifiersAvailable(request.email(), request.pseudo(), id);
        String passwordHash = request.password() == null || request.password().isBlank()
                ? null : passwordEncoder.encode(request.password());
        user.update(
                request.firstName().trim(), request.lastName().trim(), request.pseudo().trim(),
                request.email().trim(), passwordHash, request.profilePicture(), request.bio(),
                request.role(), request.status()
        );
        return UserResponse.from(userRepository.save(user));
    }

    public void delete(Long id) {
        userRepository.delete(getUser(id));
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private void ensureIdentifiersAvailable(String email, String pseudo, Long userId) {
        String normalizedEmail = email.trim();
        String normalizedPseudo = pseudo.trim();
        boolean emailTaken = userId == null
                ? userRepository.existsByEmailIgnoreCase(normalizedEmail)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, userId);
        boolean pseudoTaken = userId == null
                ? userRepository.existsByPseudoIgnoreCase(normalizedPseudo)
                : userRepository.existsByPseudoIgnoreCaseAndIdNot(normalizedPseudo, userId);
        if (emailTaken || pseudoTaken) {
            throw new DataIntegrityViolationException("L'email ou le pseudo est déjà utilisé");
        }
    }
}
