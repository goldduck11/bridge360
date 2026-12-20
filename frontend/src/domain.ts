import type { Application, Match, Status, Transition, Vacancy } from './model';

// Единственные известные имена — из seed.sql, в контракте вакансии доступен лишь companyId.
export const demoCompanies = new Map([[1, 'Демо Java'], [2, 'Демо QA']]);
export const companyName = (id: number) => demoCompanies.get(id) ?? `Компания №${id}`;
export const roleId = (id: string | null) => id === null ? 0 : id === '1' || id === '2' ? Number(id) : null;

export const labels: Record<Status,string> = {
  proposed: 'На рассмотрении', accepted: 'Одобрено', rejected: 'Отказ',
  offer_confirmed: 'Оффер подтверждён', started: 'Вышел на работу',
};
export type Action = Transition | 'propose' | 'close';
export const verbs: Record<Action,string> = {
  propose: 'Предложить компании', accept: 'Одобрить', reject: 'Отклонить',
  'confirm-offer': 'Подтвердить оффер', start: 'Отметить выход на работу', close: 'Закрыть вакансию',
};
export function actions(company: number, vacancy: Vacancy['status'], status?: Status): Action[] {
  if (vacancy !== 'open') return [];
  if (company) {
    if (status === 'proposed') return ['accept','reject'];
    if (status === 'accepted') return ['confirm-offer'];
  } else {
    if (!status) return ['propose'];
    if (status === 'offer_confirmed') return ['start'];
  }
  return [];
}
export const canClose = (company: number, status: Vacancy['status'], list: Application[]) =>
  !company && status === 'open' && list.some(a => a.status === 'started');

export interface Row {
  candidateId: number;
  name: string;
  specialization: string;
  experienceYears: number;
  salaryExpectation: number;
  match?: Match;
  application?: Application;
}
export function combined(pool: Match[], sent: Application[], showSent: boolean): Row[] {
  if (showSent) return sent.map(a => ({...a, name:a.candidateName, application:a}));
  const byId = new Map(sent.map(a => [a.candidateId, a]));
  return pool.map(m => ({...m, match:m, application:byId.get(m.candidateId)}));
}
export function filterRows(rows: Row[], text: string, filter: string, order = '') {
  const needle = text.trim().toLowerCase();
  const result = rows.filter(r => {
    if (!`${r.name} ${r.specialization}`.toLowerCase().includes(needle)) return false;
    if (filter === 'fresh') return !r.application;
    if (filter === 'perfect') return r.match?.score === 3;
    return filter === 'all' || r.application?.status === filter;
  });
  const direction = order.startsWith('-') ? -1 : 1;
  switch (order.replace(/^-/,'')) {
    case 'name': return result.sort((a,b) => direction * a.name.localeCompare(b.name,'ru'));
    case 'salary': return result.sort((a,b) => direction * (a.salaryExpectation-b.salaryExpectation));
    case 'score': return result.sort((a,b) => direction * ((a.match?.score ?? 0)-(b.match?.score ?? 0)));
    default: return result;
  }
}
const plural = new Intl.PluralRules('ru');
const amount = new Intl.NumberFormat('ru-RU', {maximumFractionDigits:2});
export const money = (n: number) => amount.format(n);
export const budget = (min: number, max: number) => min === max ? money(max) : `${money(min)} – ${money(max)}`;
export function years(n: number) {
  const form = plural.select(n);
  return `${n} ${form === 'one' ? 'год' : form === 'few' ? 'года' : 'лет'}`;
}
export const minimum = (n: number) => !n ? 'Без опыта' : `От ${n} ${plural.select(n) === 'one' ? 'года' : 'лет'}`;
