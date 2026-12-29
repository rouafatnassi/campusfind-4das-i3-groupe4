package tn.esprit.usermanagement.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.domain.UserStatus;
import tn.esprit.usermanagement.repository.UserRepository;
import tn.esprit.usermanagement.web.CreateUserRequest;
import tn.esprit.usermanagement.web.UpdateOwnProfileRequest;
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

    public UserResponse currentProfile(Jwt token) {
        return UserResponse.from(getOrCreateKeycloakUser(token));
    }

    public UserResponse updateCurrentProfile(Jwt token, UpdateOwnProfileRequest request) {
        User user = getOrCreateKeycloakUser(token);
        ensureIdentifiersAvailable(user.getEmail(), request.pseudo(), user.getId());
        user.updateProfile(
                request.firstName().trim(), request.lastName().trim(), request.pseudo().trim(),
                request.profilePicture(), request.bio()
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

    private User getOrCreateKeycloakUser(Jwt token) {
        String subject = token.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new AccessDeniedException("Le jeton Keycloak ne contient pas de sujet.");
        }
        Role role = roleFrom(token);

        User existing = userRepository.findByKeycloakSubject(subject).orElse(null);
        if (existing != null) {
            if (existing.getStatus() != UserStatus.ACTIVE) {
                throw new AccessDeniedException("Le compte utilisateur est désactivé.");
            }
            if (existing.getRole() != role) {
                existing.linkToKeycloak(subject, role);
                return userRepository.save(existing);
            }
            return existing;
        }

        String email = requiredClaim(token, "email");
        String pseudo = requiredClaim(token, "preferred_username");
        String firstName = firstNonBlank(token.getClaimAsString("given_name"), pseudo);
        String lastName = firstNonBlank(token.getClaimAsString("family_name"), pseudo);
        validateKeycloakProfile(firstName, lastName, pseudo, email);

        User linkedByEmail = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (linkedByEmail != null) {
            if (!Boolean.TRUE.equals(token.getClaim("email_verified"))
                    || linkedByEmail.getKeycloakSubject() != null) {
                throw new AccessDeniedException("Impossible de lier ce compte Keycloak au profil existant.");
            }
            linkedByEmail.linkToKeycloak(subject, role);
            return userRepository.save(linkedByEmail);
        }

        ensureIdentifiersAvailable(email, pseudo, null);
        User user = new User(
                firstName, lastName, pseudo, email, passwordEncoder.encode(UUID.randomUUID().toString()),
                null, null, role, UserStatus.ACTIVE, subject
        );
        return userRepository.save(user);
    }

    private Role roleFrom(Jwt token) {
        Object realmAccess = token.getClaims().get("realm_access");
        if (realmAccess instanceof Map<?, ?> claims && claims.get("roles") instanceof List<?> roles) {
            if (roles.contains(Role.ADMIN.name())) {
                return Role.ADMIN;
            }
            if (roles.contains(Role.STUDENT.name())) {
                return Role.STUDENT;
            }
        }
        throw new AccessDeniedException("Le jeton Keycloak ne contient aucun rôle CampusFind autorisé.");
    }

    private String requiredClaim(Jwt token, String claim) {
        String value = token.getClaimAsString(claim);
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le jeton Keycloak doit contenir la revendication " + claim + "."
            );
        }
        return value.trim();
    }

    private String firstNonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private void validateKeycloakProfile(String firstName, String lastName, String pseudo, String email) {
        if (firstName.length() > 80 || lastName.length() > 80
                || pseudo.length() > 40 || email.length() > 254) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Les informations du profil Keycloak dépassent les limites autorisées."
            );
        }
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
