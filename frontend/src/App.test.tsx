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

const specializationsPath = '/api/v1/vacancies/specializations';

function open(path: string, closed = false, specializations = () => Response.json(['Java','QA'])) {
  let sent = path.includes('company=1');
  const fetcher = vi.fn(async (url: string, _init: RequestInit) => {
    if (url.endsWith('/vacancies')) return Response.json([{...vacancy, status:closed ? 'closed':'open'}]);
    if (url === specializationsPath) return specializations();
    if (url === '/api/v1/candidates') return Response.json({id:1}, {status:201});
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

it('рекрутер может заменить специализацию вакансии значением из API и сохранить кандидата', async () => {
  const fetcher = open('/vacancies/1');
  await screen.findByRole('button', {name:'Предложить компании'});
  expect(fetcher.mock.calls.some(([url]) => url === specializationsPath)).toBe(false);
  fireEvent.click(screen.getByRole('button', {name:'Добавить кандидата'}));
  const input = screen.getByLabelText('Специализация') as HTMLInputElement;
  expect(input.value).toBe('Java');
  fireEvent.focus(input);
  fireEvent.click(await screen.findByRole('option', {name:'QA'}));
  const calls = fetcher.mock.calls.filter(([url]) => url === specializationsPath);
  expect(calls).toHaveLength(1);
  expect(calls[0][1]).toMatchObject({method:'GET', headers:{'X-Role':'RECRUITER'}});
  expect(input.value).toBe('QA');
  fireEvent.change(screen.getByLabelText('Имя и фамилия'), {target:{value:'Анна'}});
  fireEvent.change(screen.getByLabelText('Опыт, лет'), {target:{value:'2'}});
  fireEvent.change(screen.getByLabelText('Ожидаемая зарплата'), {target:{value:'120000'}});
  fireEvent.submit(screen.getByRole('form'));
  await screen.findByText('Кандидат добавлен в базу');
  const post = fetcher.mock.calls.find(([url]) => url === '/api/v1/candidates')!;
  expect(JSON.parse(String(post[1].body))).toMatchObject({specialization:'QA'});
});

it('фильтрует варианты при вводе и позволяет выбрать специализацию с клавиатуры', async () => {
  open('/vacancies');
  fireEvent.click(screen.getByRole('button', {name:'Добавить кандидата'}));
  const input = screen.getByLabelText('Специализация') as HTMLInputElement;
  fireEvent.change(input, {target:{value:'q'}});
  await screen.findByRole('option', {name:'QA'});
  expect(screen.queryByRole('option', {name:'Java'})).toBeNull();
  fireEvent.keyDown(input, {key:'ArrowDown'});
  fireEvent.keyDown(input, {key:'Enter'});
  expect(input.value).toBe('QA');
  expect(input.getAttribute('aria-expanded')).toBe('false');
});

it('раскрывает весь список по кнопке, Escape оставляет свой вариант и форму открытыми', async () => {
  open('/vacancies');
  fireEvent.click(screen.getByRole('button', {name:'Добавить кандидата'}));
  const input = screen.getByLabelText('Специализация') as HTMLInputElement;
  fireEvent.change(input, {target:{value:'Rust'}});
  fireEvent.click(await screen.findByRole('button', {name:'Показать специализации'}));
  expect(screen.getByRole('option', {name:'Java'})).toBeTruthy();
  fireEvent.click(screen.getByRole('button', {name:'Скрыть специализации'}));
  expect(screen.queryByRole('listbox')).toBeNull();
  fireEvent.keyDown(input, {key:'ArrowDown'});
  expect(screen.getByRole('listbox')).toBeTruthy();
  expect(fireEvent.keyDown(input, {key:'Escape'})).toBe(false);
  expect(screen.queryByRole('listbox')).toBeNull();
  expect(input.value).toBe('Rust');
  expect(screen.getByRole('dialog')).toBeTruthy();
});

it.each([200, 503])('при ответе %s без вариантов остаётся ручной ввод', async status => {
  open('/vacancies', false, () => Response.json([], {status}));
  fireEvent.click(screen.getByRole('button', {name:'Добавить кандидата'}));
  const input = screen.getByLabelText('Специализация') as HTMLInputElement;
  fireEvent.change(input, {target:{value:'Rust'}});
  await screen.findByText(/введите специализацию вручную/i);
  expect(input.value).toBe('Rust');
  expect(screen.queryByRole('listbox')).toBeNull();
});

it('при создании вакансии компания не запрашивает список для рекрутера', async () => {
  const fetcher = open('/vacancies?company=1');
  fireEvent.click(screen.getByRole('button', {name:'Создать вакансию'}));
  await screen.findByLabelText('Название вакансии');
  expect(fetcher.mock.calls.some(([url]) => url === specializationsPath)).toBe(false);
});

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
