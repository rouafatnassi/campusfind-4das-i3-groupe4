export type SpaceType = 'AMPHI' | 'COMPUTER_LAB' | 'CLASSROOM';
export type NoiseLevel = 'SILENT' | 'MODERATE' | 'NOISY';
export type SpaceStatus = 'ACTIVE' | 'MAINTENANCE' | 'INACTIVE';
export type ReservationStatus = 'CONFIRMED' | 'CANCELLED';

export interface SpaceLocation {
  block: string;
  floor: number;
  roomName: string;
}

export interface Equipment {
  id: number;
  name: string;
  description: string;
}

/** StudySpaceResponse */
export interface StudySpace {
  id: number;
  name: string;
  capacity: number;
  spaceType: SpaceType;
  noiseLevel: NoiseLevel;
  status: SpaceStatus;
  openingTime: string;   // HH:mm:ss
  closingTime: string;   // HH:mm:ss
  description: string;
  location: SpaceLocation;
  equipments: Equipment[];
}

/** StudySpaceRequest (administration des salles) */
export interface StudySpaceRequest extends Omit<StudySpace, 'id' | 'equipments'> {
  equipmentIds: number[];
}

/** ReservationRequest */
export interface ReservationRequest {
  studentId: string;
  reservationDate: string; // yyyy-MM-dd
  startTime: string;       // HH:mm:ss
  endTime: string;         // HH:mm:ss
  attendeeCount: number;
  sessionId?: string;
  groupId?: string;
  studySpaceId: number;
}

/** ReservationResponse */
export interface Reservation {
  id: number;
  studentId: string;
  reservationDate: string;
  startTime: string;
  endTime: string;
  attendeeCount: number;
  status: ReservationStatus;
  sessionId: string | null;
  groupId: string | null;
  createdAt: string;
  cancelledAt: string | null;
  studySpaceId: number;
}

export const LIBELLES_TYPE: Record<SpaceType, string> = {
  AMPHI: 'Amphithéâtre',
  COMPUTER_LAB: 'Salle informatique',
  CLASSROOM: 'Salle de cours'
};

export const LIBELLES_BRUIT: Record<NoiseLevel, string> = {
  SILENT: 'Silencieux',
  MODERATE: 'Modéré',
  NOISY: 'Animé'
};

export const LIBELLES_STATUT_SALLE: Record<SpaceStatus, string> = {
  ACTIVE: 'DISPONIBLE',
  MAINTENANCE: 'EN MAINTENANCE',
  INACTIVE: 'FERMÉE'
};

export const LIBELLES_STATUT_RESERVATION: Record<ReservationStatus, string> = {
  CONFIRMED: 'CONFIRMÉE',
  CANCELLED: 'ANNULÉE'
};
