package tn.esprit.usermanagement.web;

import java.time.LocalDateTime;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.domain.UserStatus;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String pseudo,
        String email,
        String profilePicture,
        String bio,
        Role role,
        UserStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(), user.getFirstName(), user.getLastName(), user.getPseudo(),
                user.getEmail(), user.getProfilePicture(), user.getBio(), user.getRole(),
                user.getStatus(), user.getCreatedAt(), user.getUpdatedAt()
        );
    }
}
