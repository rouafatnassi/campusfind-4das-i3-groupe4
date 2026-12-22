export type TypeAnnonce = 'PERDU' | 'TROUVE';
export type CategorieAnnonce = 'ELECTRONIQUE' | 'DOCUMENTS' | 'VETEMENTS' | 'ACCESSOIRES' | 'AUTRE';
export type StatutAnnonce = 'NON_RECUPERE' | 'EN_COURS' | 'RECUPERE';

export interface Annonce {
  idAnnonce: number;
  titre: string;
  description: string;
  type: TypeAnnonce;
  categorie: CategorieAnnonce;
  lieu: string;
  datePublication: string;
  statut: StatutAnnonce;
  idPublieur: number;
  nomPublieur: string;
  photos?: string[];
}

export interface MessageAnnonce {
  idMessage: number;
  contenu: string;
  dateEnvoi: string;
  nomExpediteur: string;
  idExpediteur: number;
  annonce?: Annonce | null;
}
