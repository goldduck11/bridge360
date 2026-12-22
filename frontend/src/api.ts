import type {
  Application, Candidate, Decision, HistoryEntry, Match, NewCandidate, NewVacancy,
  RelocationItem, Summary, Transition, Vacancy, VacancyStat,
} from './model';

const messages: Record<string, string> = {
  DUPLICATE_APPLICATION: 'Кандидатуру уже отправили. Проверьте раздел «Предложенные».',
  VACANCY_CLOSED: 'Вакансия уже закрыта. Доступны только история и релокация.',
  INVALID_STATUS: 'Статус изменился. Проверьте историю решений.',
  ALREADY_CONFIRMED: 'Оффер уже подтверждён.',
  NO_STARTED_APPLICATION: 'Сначала отметьте выход сотрудника на работу.',
  FORBIDDEN: 'Для выбранной роли эти данные недоступны.',
  VALIDATION_ERROR: 'Проверьте значения полей и попробуйте ещё раз.',
  COMPANY_NOT_FOUND: 'Компания не найдена. Выберите другую демороль.',
  CANDIDATE_NOT_FOUND: 'Профиль кандидата больше не доступен.',
  VACANCY_NOT_FOUND: 'Вакансия не найдена.',
};

export class ApiError extends Error {
  constructor(readonly status: number, readonly code: string) {
    super(messages[code] ?? (status >= 500 || !status
      ? 'Нет ответа от сервера Bridge360. Проверьте соединение и повторите.'
      : `Сервер отклонил запрос (код ${status}).`));
  }
}

// Демоконтекст — не авторизация. Java API проверяет эти заголовки для каждого запроса.
export function api(company: number) {
  async function request(path: string, method: string, body?: unknown, signal?: AbortSignal) {
    const headers: Record<string, string> = { 'X-Role': company ? 'COMPANY' : 'RECRUITER' };
    if (company) headers['X-Company-Id'] = String(company);
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const timeout = AbortSignal.timeout(15000);
    let response: Response;
    try {
      response = await fetch('/api/v1/' + path, {
        method, headers, body: JSON.stringify(body), cache: 'no-store',
        signal: signal ? AbortSignal.any([signal, timeout]) : timeout,
      });
    } catch (error) {
      if (signal?.aborted) throw error;
      throw new ApiError(0, 'OFFLINE');
    }
    if (!response.ok) {
      const problem = await response.json().catch(() => null);
      throw new ApiError(response.status, problem?.code ?? 'UNKNOWN');
    }
    return response;
  }
  async function json<T>(path: string, method = 'GET', body?: unknown, signal?: AbortSignal): Promise<T> {
    const response = await request(path, method, body, signal);
    return response.json().catch(() => { throw new ApiError(502, 'INVALID_RESPONSE'); });
  }
  const get = <T>(path: string, signal?: AbortSignal) => json<T>(path, 'GET', undefined, signal);
  return {
    vacancies: (s?: AbortSignal) => get<Vacancy[]>('vacancies', s),
    specializations: (s?: AbortSignal) => get<string[]>('vacancies/specializations', s),
    createVacancy: (body: NewVacancy) => json<Vacancy>('vacancies', 'POST', body),
    close: (id: number) => json<Vacancy>(`vacancies/${id}/close`, 'POST'),
    candidate: (id: number, s?: AbortSignal) => get<Candidate>(`candidates/${id}`, s),
    createCandidate: (body: NewCandidate) => json<Candidate>('candidates', 'POST', body),
    matches: (id: number, s?: AbortSignal) => get<Match[]>(`vacancies/${id}/matches`, s),
    applications: (id: number, s?: AbortSignal) => get<Application[]>(`vacancies/${id}/applications`, s),
    propose: (vacancyId: number, candidateId: number) => json<Decision>('applications', 'POST', {vacancyId, candidateId}),
    decide: (id: number, action: Transition, reason?: string) => json<Decision>(
      `applications/${id}/${action}`, 'POST', action === 'reject' ? {reason} : undefined),
    history: (id: number, s?: AbortSignal) => get<HistoryEntry[]>(`applications/${id}/history`, s),
    relocation: (id: number, s?: AbortSignal) => get<RelocationItem[]>(`applications/${id}/relocation`, s),
    mark: (id: number, completed: boolean) => json<RelocationItem>(`relocation-items/${id}`, 'PATCH', {completed}),
    summary: (s?: AbortSignal) => get<Summary>('analytics/summary', s),
    stats: (s?: AbortSignal) => get<VacancyStat[]>('analytics/vacancies', s),
    async csv(id: number) {
      const response = await request(`vacancies/${id}/applications.csv`, 'GET');
      if (!response.headers.get('content-type')?.includes('text/csv')) throw new ApiError(502,'INVALID_RESPONSE');
      return new Blob(['\uFEFF', await response.blob()], {type:'text/csv;charset=utf-8'});
    },
  };
}
