package tn.esprit.usermanagement.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.UserStatus;

public record CreateUserRequest(
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Size(max = 40) String pseudo,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @Size(max = 500) String profilePicture,
        @Size(max = 1000) String bio,
        @NotNull Role role,
        UserStatus status
) {
}
