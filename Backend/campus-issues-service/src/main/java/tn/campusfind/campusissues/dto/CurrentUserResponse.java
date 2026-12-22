package tn.campusfind.campusissues.dto;

public record CurrentUserResponse(
		Long userId,
		String role,
		boolean isAdmin,
		boolean demoMode
) {
}
