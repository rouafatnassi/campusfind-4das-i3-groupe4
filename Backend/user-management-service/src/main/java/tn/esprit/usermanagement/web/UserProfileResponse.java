package tn.esprit.usermanagement.web;

import java.time.LocalDateTime;
import tn.esprit.usermanagement.domain.User;

public record UserProfileResponse(
        Long id,
        String firstName,
        String lastName,
        String pseudo,
        String email,
        String profilePicture,
        String bio,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(), user.getFirstName(), user.getLastName(), user.getPseudo(),
                user.getEmail(), user.getProfilePicture(), user.getBio(),
                user.getCreatedAt(), user.getUpdatedAt()
        );
    }
}
