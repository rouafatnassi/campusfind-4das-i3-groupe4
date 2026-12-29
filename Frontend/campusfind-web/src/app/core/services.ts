/**
 * Registre des microservices CampusFind : UNE seule source pour
 * la landing page, le menu de l'application et les couleurs.
 * Chaque equipe met a jour SA ligne (route, disponible, sousMenu) quand son module est integre.
 */
export type CodeService = 'ms1' | 'ms2' | 'ms3' | 'ms4' | 'ms5' | 'ms6' | 'ms7';

export interface ServiceCampus {
  code: CodeService;
  nom: string;
  description: string;
  icone: string;            // nom d'icone (components/icone.ts)
  route: string;            // prefixe de route dans l'application
  disponible: boolean;      // false : page "en cours d'integration"
  sousMenu?: { libelle: string; route: string }[];
  /** Nom Eureka du backend : sert a colorer les notifications par service. */
  backend?: string;
}

export const SERVICES: ServiceCampus[] = [
  {
    code: 'ms5', nom: 'Study Community', icone: 'livre', route: '/app/communaute', disponible: true,
    backend: 'study-community-service',
    description: 'Créez des groupes de révision par matière, discutez et planifiez des séances en salle ou en visio.',
    sousMenu: [
      { libelle: "Groupes d'étude", route: '/app/communaute/groupes' },
      { libelle: 'Mes séances', route: '/app/communaute/seances' },
      { libelle: 'Matières', route: '/app/communaute/matieres' }
    ]
  },
  {
    code: 'ms2', nom: "Réservation d'espaces", icone: 'porte', route: '/app/reservations', disponible: true,
    backend: 'room-reservation-service',
    description: 'Trouvez une salle libre et réservez-la pour travailler seul ou en groupe.',
    sousMenu: [
      { libelle: "Salles d'étude", route: '/app/reservations/salles' },
      { libelle: 'Réserver', route: '/app/reservations/reserver' },
      { libelle: 'Mes réservations', route: '/app/reservations/miennes' }
    ]
  },
  {
    code: 'ms3', nom: 'Objets perdus et trouvés', icone: 'loupe', route: '/app/objets-perdus', disponible: true,
    backend: 'lost-found-service',
    description: 'Déclarez un objet perdu ou trouvé et retrouvez son propriétaire grâce à la messagerie.',
    sousMenu: [
      { libelle: 'Annonces', route: '/app/objets-perdus/annonces' },
      { libelle: 'Mes déclarations', route: '/app/objets-perdus/miennes' }
    ]
  },
  {
    code: 'ms4', nom: 'Expression étudiante', icone: 'megaphone', route: '/app/expression', disponible: true,
    backend: 'student-expression-service',
    description: 'Partagez vos expériences, posez vos questions et échangez avec les étudiants.',
    sousMenu: [
      { libelle: "Fil d'expression", route: '/app/expression' }
    ]
  },
  {
    code: 'ms6', nom: 'Signalements campus', icone: 'alerte', route: '/app/signalements', disponible: true,
    backend: 'campus-issues',
    description: 'Signalez une panne ou un problème sur le campus et suivez son traitement.',
    sousMenu: [
      { libelle: 'Signalements', route: '/app/signalements/liste' },
      { libelle: 'Signaler un problème', route: '/app/signalements/nouveau' }
    ]
  },
  {
    code: 'ms7', nom: 'Notifications', icone: 'cloche', route: '/app/notifications', disponible: true,
    backend: 'notification-service',
    description: 'Recevez au bon moment les nouvelles qui vous concernent, venant de tous les services.'
  },
  {
    code: 'ms1', nom: 'Mon compte', icone: 'utilisateur', route: '/app/compte', disponible: true,
    backend: 'user-management-service',
    description: 'Gérez votre profil étudiant et vos préférences, avec un seul compte pour tout le campus.'
  }
];

export function serviceDeRoute(url: string): ServiceCampus | undefined {
  return SERVICES.find(s => url.startsWith(s.route));
}

export function serviceParCode(code: string | null | undefined): ServiceCampus | undefined {
  return SERVICES.find(s => s.code === code);
}

/** Service d'origine d'une notification ("room-reservation-service" -> ms2). */
export function serviceParBackend(nom: string | null | undefined): ServiceCampus | undefined {
  return SERVICES.find(s => s.backend === nom);
}
