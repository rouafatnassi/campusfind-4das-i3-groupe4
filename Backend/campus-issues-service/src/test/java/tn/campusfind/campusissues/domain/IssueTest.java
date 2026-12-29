package tn.campusfind.campusissues.domain;

import tn.campusfind.campusissues.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IssueTest {

	@Test
	void createIssueStartsAsSubmitted() {
		Issue issue = Issue.createIssue(4L, 9L, "  Lamp  ", "  Out  ", IssueType.ELECTRICITY);
		assertEquals(4L, issue.getUserId());
		assertEquals(9L, issue.getSpaceId());
		assertEquals("Lamp", issue.getTitle());
		assertEquals(IssueStatus.SUBMITTED, issue.getStatus());
	}

	@Test
	void changeStatusRecordsHistoryBeforeTheNewStatus() {
		Issue issue = Issue.createIssue(1L, 2L, "Door", "Stuck", IssueType.EQUIPMENT);
		IssueHistory history = issue.changeStatus(IssueStatus.IN_PROGRESS, 8L, " Technician assigned ");
		assertEquals(IssueStatus.IN_PROGRESS, issue.getStatus());
		assertEquals(IssueStatus.SUBMITTED, history.getOldStatus());
		assertEquals(IssueStatus.IN_PROGRESS, history.getNewStatus());
		assertEquals(8L, history.getChangedBy());
		assertEquals("Technician assigned", history.getNote());
		assertEquals(1, issue.getHistory().size());
	}

	@Test
	void submittedIsNotAnAdminStatus() {
		Issue issue = Issue.createIssue(1L, 2L, "Door", "Stuck", IssueType.OTHER);
		assertThrows(ApiException.class, () -> issue.changeStatus(IssueStatus.SUBMITTED, 8L, "no"));
	}

	@Test
	void updateIsRejectedAfterTheIssueLeavesSubmitted() {
		Issue issue = Issue.createIssue(1L, 2L, "Door", "Stuck", IssueType.OTHER);
		issue.changeStatus(IssueStatus.IN_PROGRESS, 8L, "Assigned");
		assertThrows(ApiException.class, () -> issue.updateIssue("New", "Desc", IssueType.CLEANLINESS, 3L));
	}

	@Test
	void changeStatusRequiresNonBlankNote() {
		Issue issue = Issue.createIssue(1L, 2L, "Door", "Stuck", IssueType.OTHER);
		assertThrows(ApiException.class, () -> issue.changeStatus(IssueStatus.IN_PROGRESS, 8L, "   "));
		assertThrows(ApiException.class, () -> issue.changeStatus(IssueStatus.IN_PROGRESS, 8L, null));
	}

	@Test
	void finalizedIssueCannotTransitionAgain() {
		Issue issue = Issue.createIssue(1L, 2L, "Door", "Stuck", IssueType.OTHER);
		issue.changeStatus(IssueStatus.RESOLVED, 8L, "Fixed");
		assertThrows(ApiException.class, () -> issue.changeStatus(IssueStatus.IN_PROGRESS, 8L, "Reopen"));
	}
}
