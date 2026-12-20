// @vitest-environment jsdom
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import type { Application, HistoryEntry, RelocationItem, Status } from '../model';
import { Tracking } from './Tracking';

const calls = vi.hoisted(() => ({ history: vi.fn(), relocation: vi.fn(), mark: vi.fn() }));
vi.mock('../api', () => ({ api: (company: number) => ({
  history: (id: number, signal: AbortSignal) => calls.history(company, id, signal),
  relocation: (id: number, signal: AbortSignal) => calls.relocation(company, id, signal),
  mark: (id: number, completed: boolean) => calls.mark(company, id, completed),
}) }));

const application: Application = {
  applicationId: 31, candidateId: 9, candidateName: 'Иван', specialization: 'Java',
  experienceYears: 4, salaryExpectation: 180000, status: 'offer_confirmed',
};
const entry: HistoryEntry = {
  fromStatus: null, toStatus: 'proposed', role: 'recruiter', reason: null,
  createdAt: '2026-12-19T23:28:52.163217',
};
const visa: RelocationItem = { id: 64, itemName: 'Виза', completed: false };

beforeEach(() => {
  vi.resetAllMocks();
  calls.history.mockResolvedValue([entry]);
  calls.relocation.mockResolvedValue([visa]);
});
afterEach(cleanup);

function show(company = 0, status: Status = 'offer_confirmed') {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: Infinity } } });
  const view = (role: number) => (
    <QueryClientProvider client={client}>
      <Tracking company={role} application={{ ...application, status }} />
    </QueryClientProvider>
  );
  const { rerender } = render(view(company));
  return { client, switchRole: (role: number) => rerender(view(role)) };
}

it.each(['proposed', 'accepted', 'rejected'] as const)('при %s рекрутер видит только историю', async status => {
  show(0, status);
  const event = await screen.findByText('Кандидатура отправлена');
  expect(event.closest('li')?.querySelector('time')?.dateTime).toBe(entry.createdAt);
  expect(calls.history).toHaveBeenCalledWith(0, 31, expect.any(AbortSignal));
  expect(calls.relocation).not.toHaveBeenCalled();
  expect(screen.queryByText('Релокация')).toBeNull();
});

it('показывает компании причину отказа и не запрашивает чек-лист', async () => {
  calls.history.mockResolvedValue([entry, { ...entry, fromStatus: 'proposed', toStatus: 'rejected',
    role: 'company', reason: 'Нужны три года опыта', createdAt: '2026-12-20T09:30:00' }]);
  show(1, 'rejected');
  expect(await screen.findByText('Нужны три года опыта')).toBeTruthy();
  expect(screen.getAllByRole('listitem')).toHaveLength(2);
  expect(calls.relocation).not.toHaveBeenCalled();
});

it('при смене роли скрывает данные рекрутера и использует отдельный ключ истории', async () => {
  const { client, switchRole } = show();
  await screen.findByRole('checkbox', { name: 'Виза' });
  expect(calls.relocation).toHaveBeenCalledWith(0, 31, expect.any(AbortSignal));
  expect(client.getQueryData([0, 'relocation', 31])).toEqual([visa]);
  calls.history.mockResolvedValue([]);
  switchRole(2);
  expect(screen.queryByRole('checkbox')).toBeNull();
  expect(screen.queryByText('Кандидатура отправлена')).toBeNull();
  await waitFor(() => expect(client.getQueryData([2, 'history', 31])).toEqual([]));
  expect(calls.history).toHaveBeenCalledWith(2, 31, expect.any(AbortSignal));
  expect(calls.relocation).toHaveBeenCalledTimes(1);
});

it('после выхода сохраняет отметку один раз, ждёт ответа и обновляет прогресс', async () => {
  let finish!: (item: RelocationItem) => void;
  calls.mark.mockReturnValue(new Promise<RelocationItem>(resolve => { finish = resolve; }));
  const { client } = show(0, 'started');
  const input = await screen.findByRole<HTMLInputElement>('checkbox', { name: 'Виза' });
  fireEvent.click(input);
  await waitFor(() => expect(input.disabled).toBe(true));
  expect(calls.mark).toHaveBeenCalledWith(0, 64, true);
  expect(screen.getByText('0 из 1')).toBeTruthy();
  finish({ ...visa, completed: true });
  await screen.findByText('1 из 1');
  expect(input.checked).toBe(true);
  expect(input.disabled).toBe(false);
  expect(calls.mark).toHaveBeenCalledTimes(1);
  expect(client.getQueryData([0, 'relocation', 31])).toEqual([{ ...visa, completed: true }]);
});

it('после ошибки PATCH оставляет отметку без изменений и позволяет повторить снятие', async () => {
  calls.relocation.mockResolvedValue([{ ...visa, completed: true }]);
  calls.mark.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce(visa);
  show();
  const input = await screen.findByRole<HTMLInputElement>('checkbox', { name: 'Виза' });
  fireEvent.click(input);
  await screen.findByRole('alert');
  expect(input.checked).toBe(true);
  fireEvent.click(screen.getByRole('button', { name: /повторить сохранение/i }));
  await screen.findByText('0 из 1');
  expect(calls.mark).toHaveBeenNthCalledWith(2, 0, 64, false);
  expect(screen.queryByRole('alert')).toBeNull();
});

it('у истории и релокации отдельные состояния загрузки, ошибки и повторные запросы', async () => {
  calls.history.mockRejectedValueOnce(new Error('offline'));
  calls.relocation.mockRejectedValueOnce(new Error('offline'));
  show();
  expect(screen.getAllByText(/Загружаем/)).toHaveLength(2);
  await waitFor(() => expect(screen.getAllByRole('alert')).toHaveLength(2));
  fireEvent.click(screen.getByRole('button', { name: /повторить загрузку истории/i }));
  await screen.findByText('Кандидатура отправлена');
  expect(calls.relocation).toHaveBeenCalledTimes(1);
  fireEvent.click(screen.getByRole('button', { name: /повторить загрузку чек-листа/i }));
  await screen.findByRole('checkbox', { name: 'Виза' });
  expect(screen.queryByRole('alert')).toBeNull();
});
