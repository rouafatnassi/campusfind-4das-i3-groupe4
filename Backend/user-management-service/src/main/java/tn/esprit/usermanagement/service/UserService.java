package tn.esprit.usermanagement.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.domain.UserStatus;
import tn.esprit.usermanagement.repository.UserRepository;
import tn.esprit.usermanagement.web.UpdateOwnProfileRequest;
import tn.esprit.usermanagement.web.UpdateUserRequest;
import tn.esprit.usermanagement.web.UserProfileResponse;
import tn.esprit.usermanagement.web.UserResponse;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserProfileResponse findOwnProfile(Jwt jwt, Role role) {
        return UserProfileResponse.from(currentUser(jwt, role));
    }

    public UserProfileResponse updateOwnProfile(Jwt jwt, Role role, UpdateOwnProfileRequest request) {
        User user = currentUser(jwt, role);
        ensurePseudoAvailable(request.pseudo().trim(), user.getId());
        user.updateProfile(request.firstName().trim(), request.lastName().trim(),
                request.pseudo().trim(), request.profilePicture(), request.bio());
        return UserProfileResponse.from(user);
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
    public UserResponse findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .map(UserResponse::from)
                .orElseThrow(() -> new UserNotFoundException(email));
    }

    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = getUser(id);
        ensurePseudoAvailable(request.pseudo().trim(), id);
        user.updateProfile(request.firstName().trim(), request.lastName().trim(),
                request.pseudo().trim(), request.profilePicture(), request.bio());
        user.changeStatus(request.status());
        return UserResponse.from(user);
    }

    /** Désactivation : un profil supprimé serait recréé à la connexion suivante. */
    public void deactivate(Long id) {
        getUser(id).changeStatus(UserStatus.INACTIVE);
    }

    /** Retrouve le profil lié au token, ou le crée à la première connexion. */
    private User currentUser(Jwt jwt, Role role) {
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Le jeton doit contenir un email");
        }
        User user = userRepository.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> createProfile(jwt, email, role));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte désactivé ou suspendu");
        }
        user.syncFromKeycloak(email, role);
        return user;
    }

    private User createProfile(Jwt jwt, String email, Role role) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DataIntegrityViolationException("Email déjà utilisé");
        }
        String username = claim(jwt, "preferred_username", email);
        String pseudo = limit(username, 40);
        if (userRepository.existsByPseudoIgnoreCase(pseudo)) {
            pseudo = limit(username, 31) + "-" + limit(jwt.getSubject(), 8);
        }
        return userRepository.save(new User(jwt.getSubject(),
                limit(claim(jwt, "given_name", username), 80),
                limit(claim(jwt, "family_name", username), 80),
                pseudo, email, role));
    }

    private static String claim(Jwt jwt, String name, String fallback) {
        String value = jwt.getClaimAsString(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String limit(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    private User getUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private void ensurePseudoAvailable(String pseudo, Long userId) {
        if (userRepository.existsByPseudoIgnoreCaseAndIdNot(pseudo, userId)) {
            throw new DataIntegrityViolationException("Pseudo déjà utilisé");
        }
    }
}
