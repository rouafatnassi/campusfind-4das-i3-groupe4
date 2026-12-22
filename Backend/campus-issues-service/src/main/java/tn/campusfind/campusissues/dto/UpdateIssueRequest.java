package tn.campusfind.campusissues.dto;

import tn.campusfind.campusissues.domain.IssueType;
import jakarta.validation.constraints.Size;

public record UpdateIssueRequest(
		@Size(max = 200) String title,
		@Size(max = 4000) String description,
		IssueType type,
		Long spaceId
) {
}
