package tn.esprit.usermanagement.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import tn.esprit.usermanagement.domain.UserStatus;

public record UpdateUserRequest(
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Size(max = 40) String pseudo,
        @Size(max = 500) String profilePicture,
        @Size(max = 1000) String bio,
        @NotNull UserStatus status
) {
}
