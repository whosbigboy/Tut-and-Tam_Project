export type Role = "MANAGER" | "GUIDE" | "TOURIST";

export interface Session {
  token: string;
  role: Role;
  userId: string;
  fio: string;
}

export interface ManagerProfile {
  id: string;
  fio: string;
  email: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  sort: string;
}

export interface LoginResponse {
  authenticated: boolean;
  userId: string | null;
  fio: string | null;
  role: Role | null;
  token: string | null;
}

export interface TouristIdentity {
  touristId: string;
  fio: string;
}

export interface ContractCheck {
  found: boolean;
  members: TouristIdentity[];
  matchedTouristId?: string | null;
  matchedFio?: string | null;
}

export interface Tour {
  id: string;
  name: string;
  description: string | null;
  active: boolean;
  direction: string | null;
  country?: string | null;
  timezone?: string | null;
  imageUrl?: string | null;
  price: number | null;
  startDate: string | null;
  finishDate: string | null;
  capacity: number | null;
  durationDays?: number | null;
  groups: number;
  events: number;
  createdAt?: string | null;
}

export interface TourPayload {
  name: string;
  description: string | null;
  active: boolean;
  direction: string | null;
  country?: string | null;
  timezone?: string | null;
  imageUrl?: string | null;
  price: number | null;
  startDate: string | null;
  finishDate: string | null;
  capacity: number | null;
  durationDays?: number | null;
}

export interface Tourist {
  id: string;
  fio: string;
  birthdate: string | null;
  phoneNumber: string | null;
  email: string | null;
  createdAt: string | null;
  tgUsername: string | null;
  medicalType: number | null;
}

export interface TouristPayload {
  fio: string;
  birthdate: string | null;
  phoneNumber: string | null;
  email: string | null;
  tgUsername: string | null;
  medicalType: number | null;
  createdAt?: string | null;
}

export interface Group {
  id: string;
  name: string;
  creationDatetime: string | null;
  managerId: string | null;
  guideId: string | null;
  guideName: string | null;
  tourId: string | null;
  tourName: string | null;
  participants: number;
  startDate: string | null;
  finishDate: string | null;
  capacity: number | null;
  status: string;
  freeSeats: number;
}

export interface GroupPayload {
  name: string;
  creationDatetime: string | null;
  managerId: string | null;
  guideId: string | null;
  tourId: string | null;
  startDate?: string | null;
  finishDate?: string | null;
  capacity?: number | null;
  status?: string | null;
}

export interface PublicGroup {
  id: string;
  name: string;
  startDate: string;
  finishDate: string;
  capacity: number;
  freeSeats: number;
  participants: number;
  guideId: string | null;
  guideName: string | null;
}

export interface PublicGuide {
  id: string;
  fio: string;
  busy: boolean;
}

export interface TemplateProgramItem {
  id: string;
  tourId: string;
  dayOffset: number;
  startTimeMinutes: number;
  startTime: string;
  finishTimeMinutes?: number | null;
  finishTime?: string | null;
  eventId?: string | null;
  eventName: string;
  description?: string | null;
  duration: number;
  type: number;
  typeLabel: string;
}

export interface TemplateProgramPayload {
  eventId?: string | null;
  dayOffset: number;
  startTimeMinutes?: number | null;
  finishTimeMinutes?: number | null;
  startTime?: string | null;
  finishTime?: string | null;
  eventName?: string | null;
  duration?: number | null;
  type?: number | null;
}

export interface GroupProgramItem {
  id: string;
  groupId: string;
  dayOffset?: number | null;
  eventId?: string | null;
  eventName: string;
  description?: string | null;
  startDate: string;
  finishDate: string;
  duration: number;
  type: number;
  typeLabel: string;
  status: number;
  statusLabel: string;
  manualStatus?: boolean;
  reminderSent: boolean;
}

export interface GroupProgramUpdatePayload {
  eventName?: string | null;
  startDate?: string | null;
  finishDate?: string | null;
  duration?: number | null;
  type?: number | null;
  status?: number | null;
  autoStatus?: boolean;
}

export interface GroupProgramEntry {
  id: string;
  groupId: string;
  groupName: string;
  tourId: string;
  tourName: string;
  eventId: string | null;
  eventName: string;
  description: string | null;
  dayOffset: number;
  startDate: string;
  finishDate: string;
  duration: number;
  type: number;
  typeLabel: string;
  status: number;
  statusLabel: string;
  colorStatus: "green" | "red" | "blue" | "gray";
  manualStatus: boolean;
}

export interface GuideOption {
  id: string;
  fio: string;
  email: string;
  socialId: string | null;
}

export interface GroupMember {
  id: string;
  touristId: string;
  touristFio: string | null;
  groupId: string;
  numberOfParticipants: number;
}

export interface EventItem {
  id: string;
  name: string;
  datetime: string | null;
  duration: number;
  type: number;
  typeLabel: string;
  description?: string | null;
}

export interface EventPayload {
  name: string;
  datetime?: string | null;
  duration: number;
  type: number;
  description?: string | null;
}

export interface JournalEntry {
  id: string;
  tourId: string;
  tourName: string | null;
  eventId: string;
  eventName: string | null;
  eventDate: string | null;
  status: number;
  statusLabel: string;
  colorStatus: "green" | "red" | "blue" | "gray";
  startDate: string;
  finishDate: string | null;
  reminderSent: boolean | null;
}

export interface JournalPayload {
  tourId: string;
  eventId: string;
  status: number;
  startDate: string;
  finishDate: string | null;
}

export interface TimelinePoint {
  journalId: string;
  eventId: string;
  eventName: string;
  eventDate: string | null;
  statusLabel: string;
  colorStatus: "green" | "red" | "blue" | "gray";
}

export interface Timeline {
  tourId: string;
  tourName: string;
  startDate: string | null;
  finishDate: string | null;
  points: TimelinePoint[];
}

export interface CurrentGroup {
  groupId: string;
  groupName: string;
  tourId: string | null;
  tourName: string | null;
  participants: number;
}

export interface SupportTicket {
  id: string;
  touristId: string;
  touristFio: string | null;
  groupId: string | null;
  groupName: string | null;
  tourId: string | null;
  tourName: string | null;
  managerId: string | null;
  managerEmail: string | null;
  message: string;
  status: "NEW" | "RESOLVED";
  createdAt: string;
  resolvedAt: string | null;
}

export interface Dashboard {
  activeTours: number;
  currentGroups: number;
  tourists: number;
  eventsToday: number;
  averageRating: number;
  openSupportTickets: number;
  upcomingEvents: {
    journalId: string;
    tourId: string;
    tourName: string | null;
    eventName: string | null;
    startsAt: string | null;
    colorStatus: string;
  }[];
  latestSupportTickets: SupportTicket[];
  groups: CurrentGroup[];
}

export interface GroupInfo {
  groupId: string;
  groupName: string;
  participants: number;
  tourId: string | null;
  tourName: string | null;
  members: TouristIdentity[];
}

export interface TourEventStatus {
  eventName: string;
  eventDate: string | null;
  status: number;
  statusLabel: string;
  colorStatus: "green" | "red" | "blue" | "gray";
}

export interface TourInfo {
  tourId: string;
  tourName: string;
  description: string | null;
  direction: string | null;
  active: boolean;
  startDate: string | null;
  finishDate: string | null;
  nextEvent: TourEventStatus | null;
  progressPercent: number;
  events: TourEventStatus[];
}

export interface GuideContact {
  guideId: string;
  guideFio: string;
  guidePhone: string | null;
  guideSocialId: string | null;
}

export interface BroadcastResult {
  recipients: number;
  deliveredTo: { chatId: string | null; fio: string }[];
  status: string;
}

export interface PublicProgramItem {
  name: string;
  datetime: string | null;
  duration: number | null;
  typeLabel: string;
  dayOffset?: number | null;
  localTime?: string | null;
}

export interface PublicTour {
  id: string;
  name: string;
  description: string | null;
  direction: string | null;
  country: string | null;
  timezone: string | null;
  price: number | null;
  startDate: string | null;
  finishDate: string | null;
  capacity: number | null;
  freeSeats: number;
  durationDays: number;
  imageUrl: string | null;
  included: string[];
  program: PublicProgramItem[];
}

export type BookingStatus = "CREATED" | "PENDING_PAYMENT" | "PAID" | "CANCELLED";

export interface BookingTourist {
  fullName: string;
  position: number;
}

export interface BookingContract {
  id: string;
  contractNumber: string;
  tourId: string | null;
  tourName: string | null;
  tourDirection: string | null;
  startDate: string | null;
  finishDate: string | null;
  touristsCount: number;
  customerTgUsername: string | null;
  customerEmail: string | null;
  totalPrice: number;
  status: BookingStatus;
  statusLabel: string;
  createdAt: string | null;
  paidAt: string | null;
  notificationSentAt: string | null;
  tourists: BookingTourist[];
  groupId?: string | null;
  groupName?: string | null;
  guideId?: string | null;
  guideName?: string | null;
}

export interface MedicalTypeOption {
  code: number;
  label: string;
}

export interface PublicDictionaries {
  medicalTypes: MedicalTypeOption[];
}

export interface TouristFormPayload {
  fio: string;
  phone: string;
  birthdate: string;
  medicalType: number;
  email?: string | null;
  tgUsername?: string | null;
}

export interface CreateContractPayload {
  tourId: string;
  touristsCount: number;
  tourists: TouristFormPayload[];
  groupId?: string | null;
  groupStartDate?: string | null;
  guideId?: string | null;
  soloConfirmed?: boolean;
}

export interface CreateManagerContractPayload {
  touristId: string;
  tourId: string;
}
