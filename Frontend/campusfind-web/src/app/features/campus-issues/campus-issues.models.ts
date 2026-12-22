export type IssueType = 'EQUIPMENT' | 'ELECTRICITY' | 'CLEANLINESS' | 'INTERNET' | 'OTHER';
export type IssueStatus = 'SUBMITTED' | 'IN_PROGRESS' | 'RESOLVED' | 'REJECTED';

export interface CurrentUserInfo {
  userId: number;
  role: 'ADMIN' | 'STUDENT';
  isAdmin: boolean;
  demoMode: boolean;
}

export interface IssuePhoto {
  id: number;
  issueId: number;
  imageUrl: string;
  uploadedAt: string;
}

export interface IssueComment {
  id: number;
  issueId: number;
  authorId: number;
  content: string;
  createdAt: string;
}

export interface IssueHistory {
  id: number;
  issueId: number;
  oldStatus: IssueStatus | null;
  newStatus: IssueStatus;
  changedBy: number;
  note: string | null;
  changedAt: string;
}

export interface IssueSummary {
  id: number;
  userId: number;
  spaceId: number | null;
  title: string;
  description: string;
  type: IssueType;
  status: IssueStatus;
  createdAt: string;
  updatedAt: string;
}

export interface IssueDetail extends IssueSummary {
  photos: IssuePhoto[];
  comments: IssueComment[];
  history: IssueHistory[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

export interface CreateIssueRequest {
  spaceId?: number | null;
  title: string;
  description: string;
  type: IssueType;
  photos?: string[];
}

export interface UpdateIssueRequest {
  title?: string;
  description?: string;
  type?: IssueType;
  spaceId?: number | null;
}

export interface ChangeStatusRequest {
  status: Exclude<IssueStatus, 'SUBMITTED'>;
  note: string;
}

export interface AddCommentRequest {
  content: string;
}

export interface AddPhotoUrlRequest {
  imageUrl: string;
}

export interface StudySpaceOption {
  id: number;
  name: string;
  location?: {
    block?: string;
    floor?: number;
    roomName?: string;
  };
}

export const ISSUE_TYPES: IssueType[] = [
  'EQUIPMENT',
  'ELECTRICITY',
  'CLEANLINESS',
  'INTERNET',
  'OTHER'
];

export const ISSUE_STATUSES: IssueStatus[] = [
  'SUBMITTED',
  'IN_PROGRESS',
  'RESOLVED',
  'REJECTED'
];

export const LABEL_ISSUE_TYPE: Record<IssueType, string> = {
  EQUIPMENT: 'Équipement',
  ELECTRICITY: 'Électricité',
  CLEANLINESS: 'Propreté',
  INTERNET: 'Internet / Wi-Fi',
  OTHER: 'Autre'
};

export const SYMBOL_ISSUE_TYPE: Record<IssueType, string> = {
  EQUIPMENT: '🖥️',
  ELECTRICITY: '⚡',
  CLEANLINESS: '🧹',
  INTERNET: '📶',
  OTHER: '📌'
};

export const LABEL_ISSUE_STATUS: Record<IssueStatus, string> = {
  SUBMITTED: 'Soumis',
  IN_PROGRESS: 'En cours',
  RESOLVED: 'Résolu',
  REJECTED: 'Rejeté'
};

export const BADGE_ISSUE_STATUS: Record<IssueStatus, string> = {
  SUBMITTED: 'orange',
  IN_PROGRESS: 'bleu',
  RESOLVED: 'vert',
  REJECTED: 'rouge'
};

export const SORT_OPTIONS: { value: string; label: string }[] = [
  { value: 'createdAt,desc', label: 'Plus récents' },
  { value: 'createdAt,asc', label: 'Plus anciens' },
  { value: 'updatedAt,desc', label: 'Dernière mise à jour' },
  { value: 'title,asc', label: 'Titre (A → Z)' }
];

export const MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024;
export const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp', 'image/gif'];
const ALLOWED_IMAGE_EXT = /\.(jpe?g|png|webp|gif)$/i;

export function validateImageFile(file: File): string | null {
  const validMime = file.type ? ALLOWED_IMAGE_TYPES.includes(file.type.toLowerCase()) : false;
  const validExt = ALLOWED_IMAGE_EXT.test(file.name || '');
  if (!validMime && !validExt) {
    return `« ${file.name} » : format non supporté. Utilisez JPEG, PNG, WEBP ou GIF.`;
  }
  if (file.size === 0) {
    return `« ${file.name} » : le fichier est vide.`;
  }
  if (file.size > MAX_IMAGE_SIZE_BYTES) {
    return `« ${file.name} » : la taille dépasse la limite de 5 Mo.`;
  }
  return null;
}

export function allowedNextStatuses(current: IssueStatus): Exclude<IssueStatus, 'SUBMITTED'>[] {
  if (current === 'SUBMITTED') return ['IN_PROGRESS', 'RESOLVED', 'REJECTED'];
  if (current === 'IN_PROGRESS') return ['RESOLVED', 'REJECTED'];
  return [];
}

export function isFinalStatus(status: IssueStatus): boolean {
  return status === 'RESOLVED' || status === 'REJECTED';
}
