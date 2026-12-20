export interface NewVacancy {
  title: string;
  specialization: string;
  minExperienceYears: number;
  salaryMin?: number;
  salaryBudgetMax: number;
}
export interface Vacancy extends NewVacancy {
  id: number;
  companyId: number;
  salaryMin: number;
  status: 'open' | 'closed';
}
export interface NewCandidate {
  name: string;
  email?: string;
  specialization: string;
  experienceYears: number;
  salaryExpectation: number;
}
export interface Candidate extends Omit<NewCandidate, 'email'> {
  id: number;
  email: string | null;
}
export interface Criterion {
  name: 'specialization' | 'experience' | 'salary';
  passed: boolean;
  explanation: string;
}
export interface Match extends Omit<NewCandidate, 'email'> {
  candidateId: number;
  score: number;
  criteria: Criterion[];
}
export type Status = 'proposed' | 'accepted' | 'rejected' | 'offer_confirmed' | 'started';
export type Transition = 'accept' | 'reject' | 'confirm-offer' | 'start';
export interface Application extends Omit<NewCandidate, 'name' | 'email'> {
  applicationId: number;
  candidateId: number;
  candidateName: string;
  status: Status;
}
export interface Decision {
  id: number;
  vacancyId: number;
  candidateId: number;
  status: Status;
}
export interface HistoryEntry {
  fromStatus: Status | null;
  toStatus: Status;
  role: string;
  reason: string | null;
  createdAt: string;
}
export interface RelocationItem { id: number; itemName: string; completed: boolean }
export interface Summary {
  vacancies: { open: number; closed: number };
  applications: Record<Exclude<Status, 'offer_confirmed'> | 'offerConfirmed', number>;
}
export interface VacancyStat { vacancyId: number; title: string; proposals: number }
