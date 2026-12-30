export type CategoriePublication = 'EXPERIENCE' | 'QUESTION' | 'CONSEIL' | 'DISCUSSION';
export type TypeReaction = 'LIKE' | 'SUPPORT' | 'INTERESTING';
export type TypeCibleSignalement = 'PUBLICATION' | 'COMMENT';
export type StatutSignalement = 'PENDING' | 'RESOLVED' | 'DISMISSED';

export interface PageReponse<T> {
  content: T[];
  page?: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
  totalElements?: number;
  totalPages?: number;
  size?: number;
  number?: number;
}

export interface Publication {
  id: number;
  auteurId: number | null;
  contenu: string;
  estAnonyme: boolean;
  categorie: CategoriePublication;
  dateCreation: string;
  dateModification: string;
  statut: string;
  imageUrl: string | null;
  estMienne?: boolean;
}

export interface Commentaire {
  id: number;
  publicationId: number;
  auteurId: number;
  parentCommentaireId: number | null;
  contenu: string;
  dateCreation: string;
  dateModification: string;
  statut: string;
}

export interface Reaction {
  id: number;
  publicationId: number;
  utilisateurId: number;
  type: TypeReaction;
  dateCreation: string;
}

export interface Signalement {
  id: number;
  auteurId: number;
  targetType: TypeCibleSignalement;
  targetId: number;
  motif: string;
  statut: StatutSignalement;
  dateCreation: string;
  dateTraitement: string | null;
}

export interface CreatePublicationRequest {
  auteurId: number;
  contenu: string;
  estAnonyme: boolean;
  categorie: CategoriePublication;
  image: File | null;
}

export interface UpdatePublicationRequest {
  supprimerImage?: boolean;
  contenu: string;
  estAnonyme: boolean;
  categorie: CategoriePublication;
  image: File | null;
}

export interface CreateCommentRequest {
  auteurId: number;
  contenu: string;
  parentCommentaireId?: number;
}

export interface CreateReportRequest {
  auteurId: number;
  publicationId?: number;
  commentaireId?: number;
  motif: string;
}

export interface ModerateReportRequest {
  statut: Exclude<StatutSignalement, 'PENDING'>;
  masquerContenu: boolean;
}

export const CATEGORIES_PUBLICATION: CategoriePublication[] = [
  'EXPERIENCE',
  'QUESTION',
  'CONSEIL',
  'DISCUSSION'
];

export const LIBELLES_CATEGORIE: Record<CategoriePublication, string> = {
  EXPERIENCE: 'Expérience',
  QUESTION: 'Question',
  CONSEIL: 'Conseil',
  DISCUSSION: 'Discussion'
};

export const TYPES_REACTION: { type: TypeReaction; libelle: string; symbole: string }[] = [
  { type: 'LIKE', libelle: "J'aime", symbole: '♥' },
  { type: 'SUPPORT', libelle: 'Je soutiens', symbole: '✦' },
  { type: 'INTERESTING', libelle: 'Intéressant', symbole: '💡' }
];

export function nombreTotal<T>(page: PageReponse<T>): number {
  return page.page?.totalElements ?? page.totalElements ?? page.content.length;
}

export function nombrePages<T>(page: PageReponse<T>): number {
  return page.page?.totalPages ?? page.totalPages ?? 0;
}
