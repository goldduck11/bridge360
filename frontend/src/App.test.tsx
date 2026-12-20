// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { App } from './App';

const vacancy = { id:1, companyId:1, title:'Java-разработчик', specialization:'Java', minExperienceYears:3,
  salaryMin:150000, salaryBudgetMax:200000, status:'open' };
const match = { candidateId:1, name:'Иван', specialization:'Java', experienceYears:4, salaryExpectation:180000,
  score:3, criteria:[{name:'specialization', passed:true, explanation:'Специализация совпадает'}] };
const application = {...match, candidateName:'Иван', applicationId:3, status:'proposed'};

beforeEach(() => {
  HTMLDialogElement.prototype.showModal = function () { this.open = true; };
  HTMLDialogElement.prototype.close = function () { this.open = false; };
});
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

function open(path: string, closed = false) {
  let sent = path.includes('company=1');
  const fetcher = vi.fn(async (url: string, _init: RequestInit) => {
    if (url.endsWith('/vacancies')) return Response.json([{...vacancy, status:closed ? 'closed':'open'}]);
    if (url.endsWith('/vacancies/1/matches')) return Response.json([match]);
    if (url.endsWith('/vacancies/1/applications')) return Response.json(sent ? [application] : []);
    if (url.endsWith('/candidates/1')) return Response.json({...match,id:1,email:null});
    if (url.endsWith('/api/v1/applications')) {
      sent = true;
      return Response.json({code:'DUPLICATE_APPLICATION'}, {status:409});
    }
    return Response.json([]);
  });
  vi.stubGlobal('fetch', fetcher);
  render(<MemoryRouter initialEntries={[path]}><App /></MemoryRouter>);
  return fetcher;
}

it('компания работает только с предложенными ей кандидатами', async () => {
  const fetcher = open('/vacancies/1?company=1');
  await screen.findByRole('button', {name:'Одобрить'});
  expect(screen.queryByRole('button', {name:'Добавить кандидата'})).toBeNull();
  expect(fetcher.mock.calls.every(([url]) => !url.includes('/matches') && !url.includes('/relocation'))).toBe(true);
  expect(fetcher.mock.calls.every(([, options]) => new Headers(options.headers).get('X-Company-Id') === '1')).toBe(true);
});

it('закрытая вакансия не загружает подбор', async () => {
  const fetcher = open('/vacancies/1',true);
  await screen.findByText('Закрыта');
  await waitFor(() => expect(fetcher.mock.calls.some(([url]) => url.endsWith('/applications'))).toBe(true));
  expect(fetcher.mock.calls.some(([url]) => url.endsWith('/matches'))).toBe(false);
});

it('409 из другой вкладки обновляет данные и убирает повторную отправку', async () => {
  const fetcher = open('/vacancies/1');
  fireEvent.click(await screen.findByRole('button', {name:'Предложить компании'}));
  const dialog = await screen.findByRole('dialog');
  fireEvent.submit(dialog.querySelector('form')!);
  await screen.findByText(/уже отправили/);
  await waitFor(() => expect(screen.queryByRole('button', {name:'Предложить компании'})).toBeNull());
  expect(fetcher.mock.calls.filter(([url]) => url.endsWith('/vacancies/1/applications')).length).toBeGreaterThan(1);
});

it('ссылка на недоступную вакансию не подменяется первой доступной', async () => {
  const fetcher = open('/vacancies/2?company=1');
  await screen.findByText('Вакансия недоступна');
  expect(fetcher.mock.calls).toHaveLength(1);
});

it('переход к рекрутеру сохраняет выбранную кандидатуру, но не фильтр компании', async () => {
  open('/vacancies/1?company=1&candidate=1&q=иван');
  await screen.findByRole('button', {name:'Одобрить'});
  fireEvent.click(screen.getByRole('button', {name:/Демороль/}));
  const href = screen.getByRole('link',{name:'Рекрутер'}).getAttribute('href')!;
  const url = new URL(href,'http://localhost');
  expect(url.pathname).toBe('/vacancies/1');
  expect(Object.fromEntries(url.searchParams)).toEqual({tab:'sent',candidate:'1'});
});

it('не переносит несогласованный профиль из подбора в кабинет компании', async () => {
  open('/vacancies/1?candidate=1');
  await screen.findByRole('button', {name:'Предложить компании'});
  fireEvent.click(screen.getByRole('button', {name:/Демороль/}));
  const company = screen.getByRole('link', {name:'Компания: Демо Java'});
  expect(company.getAttribute('href')).toBe('/vacancies/1?company=1');
});
