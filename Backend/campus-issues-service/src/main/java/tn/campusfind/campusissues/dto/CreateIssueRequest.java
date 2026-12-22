package tn.campusfind.campusissues.dto;

import tn.campusfind.campusissues.domain.IssueType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateIssueRequest(
		Long spaceId,
		@NotBlank @Size(max = 200) String title,
		@NotBlank @Size(max = 4000) String description,
		@NotNull IssueType type,
		List<@NotBlank @Size(max = 1000) String> photos
) {
}
