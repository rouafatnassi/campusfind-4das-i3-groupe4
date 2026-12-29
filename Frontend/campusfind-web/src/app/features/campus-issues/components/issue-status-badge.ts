import { Component, computed, input } from '@angular/core';
import { BADGE_ISSUE_STATUS, IssueStatus, LABEL_ISSUE_STATUS } from '../campus-issues.models';

@Component({
  selector: 'app-issue-status-badge',
  template: `<span class="badge" [class]="classe()">{{ libelle() }}</span>`
})
export class IssueStatusBadge {
  status = input.required<IssueStatus>();
  classe = computed(() => BADGE_ISSUE_STATUS[this.status()] ?? 'gris');
  libelle = computed(() => LABEL_ISSUE_STATUS[this.status()] ?? this.status());
}
